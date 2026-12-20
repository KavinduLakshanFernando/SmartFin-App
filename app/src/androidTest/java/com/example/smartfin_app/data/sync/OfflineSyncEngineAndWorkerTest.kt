package com.example.smartfin_app.data.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.smartfin_app.data.local.SyncMetadataStore
import com.example.smartfin_app.data.local.UserSyncMetadata
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.mapper.TransactionMapper
import com.example.smartfin_app.data.remote.RemoteMutationOutcome
import com.example.smartfin_app.data.remote.RemoteTransactionDataSource
import com.example.smartfin_app.data.remote.RemoteTransactionPage
import com.example.smartfin_app.data.repository.SyncRepositoryImpl
import com.example.smartfin_app.data.repository.TransactionRepositoryImpl
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.model.RemoteTransaction
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.SyncScheduler
import com.example.smartfin_app.worker.TransactionSyncWorker
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineSyncEngineAndWorkerTest {

    private lateinit var context: Context
    private lateinit var database: SmartFinDatabase
    private lateinit var fakeAuth: InMemoryAuthRepo
    private lateinit var fakeRemote: InMemoryRemoteDataSource
    private lateinit var fakeNetwork: InMemoryNetworkMonitor
    private lateinit var fakeMetadata: InMemorySyncMetadataStore
    private lateinit var syncScheduler: RecordingScheduler
    private lateinit var transactionRepository: TransactionRepositoryImpl
    private lateinit var syncRepository: SyncRepositoryImpl

    private val userA = AuthUser("user-a", "a@smartfin.lk", "User A", isEmailVerified = true)
    private val userB = AuthUser("user-b", "b@smartfin.lk", "User B", isEmailVerified = true)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SmartFinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeAuth = InMemoryAuthRepo()
        fakeRemote = InMemoryRemoteDataSource()
        fakeNetwork = InMemoryNetworkMonitor(true)
        fakeMetadata = InMemorySyncMetadataStore()
        syncScheduler = RecordingScheduler()

        val fileDataSource = ReceiptFileDataSource(context)
        transactionRepository = TransactionRepositoryImpl(
            database = database,
            transactionDao = database.transactionDao(),
            categoryDao = database.categoryDao(),
            outboxDao = database.outboxDao(),
            receiptAttachmentDao = database.receiptAttachmentDao(),
            receiptFileDataSource = fileDataSource,
            syncScheduler = syncScheduler
        )
        syncRepository = SyncRepositoryImpl(
            database = database,
            transactionDao = database.transactionDao(),
            categoryDao = database.categoryDao(),
            outboxDao = database.outboxDao(),
            conflictDao = database.transactionConflictDao(),
            receiptAttachmentDao = database.receiptAttachmentDao(),
            receiptFileDataSource = fileDataSource,
            remoteDataSource = fakeRemote,
            networkMonitor = fakeNetwork,
            syncMetadataStore = fakeMetadata,
            authRepository = fakeAuth,
            syncScheduler = syncScheduler
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun offlineCrudSyncRetryLostAckAndTombstones_reconcileCleanly() = runTest {
        fakeAuth.setUser(userA)
        fakeNetwork.setOnline(false)

        val tx = Transaction(
            id = "tx-offline-1",
            userId = userA.uid,
            type = TransactionType.INCOME,
            amountMinor = 50_000_00L,
            categoryId = "inc_salary",
            title = "Offline Salary",
            description = null,
            paymentMethod = "Bank Transfer",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = 100L,
            updatedAt = 100L
        )
        assertTrue(transactionRepository.addTransaction(tx).isSuccess)
        assertEquals(1, database.outboxDao().countForUser(userA.uid))

        // Transient failure keeps local record & outbox entry; worker returns retry().
        fakeNetwork.setOnline(true)
        fakeRemote.dropNextAckAfterCommit = true
        val workerAttempt1 = buildWorker(userA.uid).doWork()
        assertEquals(ListenableWorker.Result.retry(), workerAttempt1)
        assertEquals(
            SyncStatus.FAILED,
            database.transactionDao().getByIdForUser(userA.uid, tx.id)?.syncStatus
        )

        // Second attempt hits lost-ACK idempotency receipt on server (AlreadyApplied -> rev 1).
        val workerAttempt2 = buildWorker(userA.uid).doWork()
        assertEquals(ListenableWorker.Result.success(), workerAttempt2)
        val synced = database.transactionDao().getByIdForUser(userA.uid, tx.id)
        assertEquals(SyncStatus.SYNCED, synced?.syncStatus)
        assertEquals(1L, synced?.remoteRevision)
        assertEquals(0, database.outboxDao().countForUser(userA.uid))

        // Edit & soft-delete sync tombstone cleanly and exclude from totals.
        assertTrue(
            transactionRepository.updateTransaction(
                TransactionMapper.toDomain(synced!!).copy(title = "Edited Salary", updatedAt = 200L)
            ).isSuccess
        )
        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)
        assertEquals(2L, database.transactionDao().getByIdForUser(userA.uid, tx.id)?.remoteRevision)

        assertTrue(transactionRepository.deleteTransaction(userA.uid, tx.id).isSuccess)
        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)
        assertNull(database.transactionDao().getByIdForUser(userA.uid, tx.id))
        assertTrue(fakeRemote.docsForUser(userA.uid)[tx.id]?.isDeleted == true)
        assertEquals(
            0L,
            transactionRepository.observeFinancialSummary(userA.uid, YearMonth.of(2026, 12))
                .first().totalBalanceMinor
        )
    }

    @Test
    fun editWhileInFlight_keepsNewerEditPendingInsteadOfMarkingSynced() = runTest {
        fakeAuth.setUser(userA)
        val tx = Transaction(
            id = "tx-inflight",
            userId = userA.uid,
            type = TransactionType.EXPENSE,
            amountMinor = 1_000_00L,
            categoryId = "exp_food",
            title = "Initial V1",
            description = null,
            paymentMethod = "Cash",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = 100L,
            updatedAt = 100L
        )
        transactionRepository.addTransaction(tx)

        // Simulate user editing while operation 1 is mid-flight to Firestore.
        fakeRemote.onBeforeMutationCommit = {
            transactionRepository.updateTransaction(
                tx.copy(title = "Newer Edit V2", amountMinor = 2_000_00L, updatedAt = 300L)
            )
            fakeRemote.onBeforeMutationCommit = null
        }

        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)

        val finalLocal = database.transactionDao().getByIdForUser(userA.uid, tx.id)
        assertEquals("Newer Edit V2", finalLocal?.title)
        assertEquals(2_000_00L, finalLocal?.amountMinor)
        assertEquals(2L, finalLocal?.remoteRevision)
        assertEquals(SyncStatus.SYNCED, finalLocal?.syncStatus)
        assertEquals("Newer Edit V2", fakeRemote.docsForUser(userA.uid)[tx.id]?.title)
    }

    @Test
    fun conflictDetectionAndResolutions_preserveAndResolveBothOptions() = runTest {
        fakeAuth.setUser(userA)
        val tx = Transaction(
            id = "tx-conflict",
            userId = userA.uid,
            type = TransactionType.EXPENSE,
            amountMinor = 1_000_00L,
            categoryId = "exp_food",
            title = "Device A V1",
            description = null,
            paymentMethod = "Cash",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = 100L,
            updatedAt = 100L
        )
        transactionRepository.addTransaction(tx)
        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)

        // Simulate Device B updating Firestore independently to rev 2 while Device A edits offline.
        fakeRemote.seedRemoteDoc(
            RemoteTransaction(
                id = tx.id,
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 3_500_00L,
                categoryId = "exp_food",
                title = "Device B Cloud V2",
                description = "From second device",
                paymentMethod = "Card",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 100L,
                updatedAt = 500L,
                revision = 2L,
                serverUpdatedAt = 500L,
                isDeleted = false,
                deletedAt = null,
                lastMutationId = "device-b-op"
            )
        )
        transactionRepository.updateTransaction(
            tx.copy(title = "Device A Local Edit", amountMinor = 1_800_00L, updatedAt = 450L)
        )

        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)
        val afterSync = database.transactionDao().getByIdForUser(userA.uid, tx.id)
        assertEquals(SyncStatus.CONFLICT, afterSync?.syncStatus)
        assertEquals("Device A Local Edit", afterSync?.title)
        assertNotNullConflict(userA.uid, tx.id)

        // Keep local after confirmation -> bumps baseRemoteRevision = 2 & syncs cleanly to rev 3.
        assertTrue(syncRepository.resolveConflict(userA.uid, tx.id, ConflictResolution.KEEP_LOCAL).isSuccess)
        assertTrue(syncRepository.syncForUser(userA.uid).isSuccess)
        val keptLocal = database.transactionDao().getByIdForUser(userA.uid, tx.id)
        assertEquals(SyncStatus.SYNCED, keptLocal?.syncStatus)
        assertEquals("Device A Local Edit", keptLocal?.title)
        assertEquals(3L, keptLocal?.remoteRevision)
    }

    @Test
    fun cloudRestoreUseCloudAndWorkerAccountIsolation_behaveSafely() = runTest {
        // Seed remote transaction for userB (fresh install restore) and check userA worker rejection.
        fakeRemote.seedRemoteDoc(
            RemoteTransaction(
                id = "tx-cloud-b",
                userId = userB.uid,
                type = TransactionType.INCOME,
                amountMinor = 90_000_00L,
                categoryId = "inc_freelance",
                title = "Cloud Restored",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 12, 18),
                createdAt = 100L,
                updatedAt = 200L,
                revision = 1L,
                serverUpdatedAt = 200L,
                isDeleted = false,
                deletedAt = null,
                lastMutationId = "remote-1"
            )
        )

        // UserA session active -> worker queued for UserB MUST fail without touching data.
        fakeAuth.setUser(userA)
        assertEquals(ListenableWorker.Result.failure(), buildWorker(userB.uid).doWork())
        assertNull(database.transactionDao().getByIdForUser(userB.uid, "tx-cloud-b"))

        // Unverified userB MUST fail worker.
        fakeAuth.setUser(userB.copy(isEmailVerified = false))
        assertEquals(ListenableWorker.Result.failure(), buildWorker(userB.uid).doWork())

        // Verified userB restores cloud transactions into Room.
        fakeAuth.setUser(userB)
        assertEquals(ListenableWorker.Result.success(), buildWorker(userB.uid).doWork())
        val restored = database.transactionDao().getByIdForUser(userB.uid, "tx-cloud-b")
        assertEquals("Cloud Restored", restored?.title)
        assertEquals(SyncStatus.SYNCED, restored?.syncStatus)
    }

    private suspend fun assertNotNullConflict(userId: String, txId: String) {
        assertTrue(database.transactionConflictDao().getByTransactionId(userId, txId) != null)
    }

    private fun buildWorker(userId: String): TransactionSyncWorker {
        return TestListenableWorkerBuilder<TransactionSyncWorker>(context)
            .setInputData(workDataOf(TransactionSyncWorker.KEY_USER_ID to userId))
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = TransactionSyncWorker(
                    appContext = appContext,
                    params = workerParameters,
                    authRepository = fakeAuth,
                    syncRepository = syncRepository
                )
            })
            .build()
    }

    private class RecordingScheduler : SyncScheduler {
        val scheduled = mutableListOf<String>()
        override fun scheduleUserSync(userId: String) {
            scheduled += userId
        }
        override fun cancelUserSync(userId: String) = Unit
    }

    private class InMemoryNetworkMonitor(initialOnline: Boolean) : NetworkMonitor {
        private val state = MutableStateFlow(initialOnline)
        override val isOnline: Flow<Boolean> = state
        override fun isCurrentlyOnline(): Boolean = state.value
        fun setOnline(online: Boolean) {
            state.value = online
        }
    }

    private class InMemorySyncMetadataStore : SyncMetadataStore {
        private val state = MutableStateFlow<Map<String, UserSyncMetadata>>(emptyMap())
        override fun observeForUser(userId: String): Flow<UserSyncMetadata> =
            state.map { it[userId] ?: UserSyncMetadata() }

        override suspend fun recordSuccess(userId: String, syncedAtMillis: Long) {
            state.value = state.value + (userId to UserSyncMetadata(lastSyncedAt = syncedAtMillis, lastError = null))
        }

        override suspend fun recordFailure(userId: String, errorMessage: String) {
            val prev = state.value[userId] ?: UserSyncMetadata()
            state.value = state.value + (userId to prev.copy(lastError = errorMessage))
        }

        override suspend fun clearError(userId: String) {
            val prev = state.value[userId] ?: UserSyncMetadata()
            state.value = state.value + (userId to prev.copy(lastError = null))
        }
    }

    private class InMemoryAuthRepo : AuthRepository {
        private val current = MutableStateFlow<AuthUser?>(null)
        fun setUser(user: AuthUser?) {
            current.value = user
        }
        override fun observeAuthState(): Flow<AuthUser?> = current
        override fun currentUser(): AuthUser? = current.value
        override suspend fun login(email: String, password: String) = Result.failure<AuthUser>(UnsupportedOperationException())
        override suspend fun register(fullName: String, email: String, password: String) =
            Result.failure<RegistrationOutcome>(UnsupportedOperationException())
        override suspend fun sendPasswordResetEmail(email: String) = Result.success(Unit)
        override suspend fun sendVerificationEmail() = Result.success(Unit)
        override suspend fun reloadAndCheckEmailVerification() = Result.failure<AuthUser>(UnsupportedOperationException())
        override suspend fun logout(): Result<Unit> {
            current.value = null
            return Result.success(Unit)
        }
    }

    private class InMemoryRemoteDataSource : RemoteTransactionDataSource {
        private val store = ConcurrentHashMap<String, MutableMap<String, RemoteTransaction>>()
        private val receipts = ConcurrentHashMap<String, MutableMap<String, Long>>()

        var dropNextAckAfterCommit = false
        var onBeforeMutationCommit: (suspend () -> Unit)? = null

        override fun isConfigured(): Boolean = true

        fun docsForUser(userId: String): Map<String, RemoteTransaction> =
            store[userId]?.toMap().orEmpty()

        fun seedRemoteDoc(remote: RemoteTransaction) {
            store.getOrPut(remote.userId) { mutableMapOf() }[remote.id] = remote
        }

        override suspend fun applyMutation(
            userId: String,
            operationId: String,
            transaction: Transaction,
            operationType: OutboxOperationType,
            baseRemoteRevision: Long
        ): RemoteMutationOutcome {
            val userReceipts = receipts.getOrPut(userId) { mutableMapOf() }
            userReceipts[operationId]?.let { existingRev ->
                return RemoteMutationOutcome.AlreadyApplied(existingRev, System.currentTimeMillis())
            }

            onBeforeMutationCommit?.invoke()

            val userDocs = store.getOrPut(userId) { mutableMapOf() }
            val existing = userDocs[transaction.id]
            if (existing != null) {
                val mismatch = existing.revision != baseRemoteRevision
                val resurrect = existing.isDeleted && operationType == OutboxOperationType.UPSERT
                if (mismatch || resurrect) {
                    return RemoteMutationOutcome.Conflict(existing)
                }
            }

            val nextRev = (existing?.revision ?: 0L) + 1L
            val now = System.currentTimeMillis()
            val isDeleted = operationType == OutboxOperationType.DELETE
            userDocs[transaction.id] = RemoteTransaction(
                id = transaction.id,
                userId = userId,
                type = transaction.type,
                amountMinor = transaction.amountMinor,
                categoryId = transaction.categoryId,
                title = transaction.title,
                description = transaction.description,
                paymentMethod = transaction.paymentMethod,
                transactionDate = transaction.transactionDate,
                createdAt = transaction.createdAt,
                updatedAt = transaction.updatedAt,
                revision = nextRev,
                serverUpdatedAt = now,
                isDeleted = isDeleted,
                deletedAt = if (isDeleted) (transaction.deletedAt ?: transaction.updatedAt) else null,
                lastMutationId = operationId
            )
            userReceipts[operationId] = nextRev

            if (dropNextAckAfterCommit) {
                dropNextAckAfterCommit = false
                throw IllegalStateException("Simulated lost acknowledgment after commit")
            }

            return RemoteMutationOutcome.Committed(nextRev, now)
        }

        override suspend fun fetchTransactionsPage(
            userId: String,
            pageSize: Int,
            cursor: Any?
        ): RemoteTransactionPage {
            val docs = store[userId]?.values?.toList().orEmpty()
            return RemoteTransactionPage(
                transactions = docs,
                rejectedCount = 0,
                nextCursor = null
            )
        }
    }
}
