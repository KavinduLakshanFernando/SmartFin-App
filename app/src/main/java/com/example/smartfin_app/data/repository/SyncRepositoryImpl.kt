package com.example.smartfin_app.data.repository

import androidx.room.withTransaction
import com.example.smartfin_app.data.local.SyncMetadataStore
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.ReceiptAttachmentDao
import com.example.smartfin_app.data.local.dao.TransactionConflictDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.entity.OutboxEntity
import com.example.smartfin_app.data.local.entity.TransactionEntity
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.data.mapper.OutboxPayloadSerializer
import com.example.smartfin_app.data.mapper.RemoteTransactionMapper
import com.example.smartfin_app.data.mapper.TransactionMapper
import com.example.smartfin_app.data.remote.RemoteMutationOutcome
import com.example.smartfin_app.data.remote.RemoteTransactionDataSource
import com.example.smartfin_app.data.sync.NetworkMonitor
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.SyncOverallStatus
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionConflict
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.SyncRepository
import com.example.smartfin_app.domain.repository.SyncScheduler
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val database: SmartFinDatabase,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val outboxDao: OutboxDao,
    private val conflictDao: TransactionConflictDao,
    private val receiptAttachmentDao: ReceiptAttachmentDao,
    private val receiptFileDataSource: ReceiptFileDataSource,
    private val remoteDataSource: RemoteTransactionDataSource,
    private val networkMonitor: NetworkMonitor,
    private val syncMetadataStore: SyncMetadataStore,
    private val authRepository: AuthRepository,
    private val syncScheduler: SyncScheduler
) : SyncRepository {

    private val syncingUsers = MutableStateFlow<Set<String>>(emptySet())
    private val userMutexes = ConcurrentHashMap<String, Mutex>()

    override fun observeSyncOverview(userId: String?): Flow<SyncOverviewState> {
        val isConfigured = remoteDataSource.isConfigured()
        if (userId.isNullOrBlank()) {
            return networkMonitor.isOnline.map { isOnline ->
                SyncOverviewState(
                    status = if (isConfigured) {
                        if (isOnline) SyncOverallStatus.PENDING else SyncOverallStatus.OFFLINE
                    } else {
                        SyncOverallStatus.IDLE_UNCONFIGURED
                    },
                    isFirebaseConfigured = isConfigured,
                    isOnline = isOnline
                )
            }
        }

        val conflictsDomainFlow = conflictDao.observeForUser(userId).map { entities ->
            entities.mapNotNull { conflictEntity ->
                val localEntity = transactionDao.getByIdIncludingDeletedForUser(
                    userId = userId,
                    id = conflictEntity.transactionId
                ) ?: return@mapNotNull null
                TransactionConflict(
                    transactionId = conflictEntity.transactionId,
                    userId = userId,
                    localTransaction = TransactionMapper.toDomain(localEntity),
                    remoteTransaction = RemoteTransactionMapper.toConflictDomain(conflictEntity),
                    detectedAt = conflictEntity.detectedAt
                )
            }
        }

        val countsTripleFlow = combine(
            outboxDao.observePendingCountForUser(userId),
            outboxDao.observeFailedCountForUser(userId),
            conflictsDomainFlow
        ) { pendingCount, failedCount, conflicts ->
            Triple(pendingCount, failedCount, conflicts)
        }

        val statusTripleFlow = combine(
            syncMetadataStore.observeForUser(userId),
            networkMonitor.isOnline,
            syncingUsers.map { userId in it }
        ) { metadata, isOnline, isSyncing ->
            Triple(metadata, isOnline, isSyncing)
        }

        return combine(countsTripleFlow, statusTripleFlow) { counts, status ->
            val (pendingCount, failedCount, conflicts) = counts
            val (metadata, isOnline, isSyncing) = status
            val conflictCount = conflicts.size

            val overallStatus = when {
                !isConfigured -> SyncOverallStatus.IDLE_UNCONFIGURED
                isSyncing -> SyncOverallStatus.SYNCING
                conflictCount > 0 -> SyncOverallStatus.CONFLICT
                !isOnline -> SyncOverallStatus.OFFLINE
                failedCount > 0 -> SyncOverallStatus.FAILED
                pendingCount > 0 -> SyncOverallStatus.PENDING
                else -> SyncOverallStatus.SYNCED
            }

            SyncOverviewState(
                status = overallStatus,
                isFirebaseConfigured = isConfigured,
                isOnline = isOnline,
                lastSyncedAt = metadata.lastSyncedAt,
                pendingCount = pendingCount,
                failedCount = failedCount,
                conflictCount = conflictCount,
                conflicts = conflicts,
                lastErrorMessage = metadata.lastError,
                isManualSyncInProgress = isSyncing
            )
        }
    }

    override suspend fun syncForUser(userId: String): Result<Unit> {
        ensureVerifiedActiveUser(userId).onFailure { return Result.failure(it) }

        if (!remoteDataSource.isConfigured()) {
            return Result.failure(
                IllegalStateException("Cloud sync is unavailable because Firebase is not configured.")
            )
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            return Result.failure(
                IllegalStateException("You are offline. Changes will sync when you reconnect.")
            )
        }

        val mutex = userMutexes.getOrPut(userId) { Mutex() }
        return mutex.withLock {
            ensureVerifiedActiveUser(userId).onFailure { return@withLock Result.failure(it) }
            syncingUsers.update { it + userId }
            try {
                outboxDao.resetInProgressForUser(userId)

                // Pass 1: push queued local writes FIFO.
                pushPendingOperations(userId).onFailure { error ->
                    return@withLock Result.failure(error)
                }

                // Pass 2: pull remote records & tombstones using paginated queries.
                pullAndReconcile(userId).onFailure { error ->
                    return@withLock Result.failure(error)
                }

                // Pass 3: if user created another local change while Pass 1/2 ran, push it too.
                if (outboxDao.countForUser(userId) > 0) {
                    pushPendingOperations(userId).onFailure { error ->
                        return@withLock Result.failure(error)
                    }
                }

                syncMetadataStore.recordSuccess(userId, System.currentTimeMillis())
                Result.success(Unit)
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                val message = t.message ?: "Synchronization failed."
                syncMetadataStore.recordFailure(userId, message)
                Result.failure(t)
            } finally {
                outboxDao.resetInProgressForUser(userId)
                syncingUsers.update { it - userId }
            }
        }
    }

    override suspend fun resolveConflict(
        userId: String,
        transactionId: String,
        resolution: ConflictResolution
    ): Result<Unit> {
        ensureVerifiedActiveUser(userId).onFailure { return Result.failure(it) }

        return try {
            var shouldScheduleSync = false
            val attachmentFilesToDelete = mutableListOf<String>()
            database.withTransaction {
                val conflict = conflictDao.getByTransactionId(userId, transactionId)
                    ?: throw IllegalStateException("Conflict record no longer exists.")
                val existingLocal = transactionDao.getByIdIncludingDeletedForUser(userId, transactionId)
                val now = System.currentTimeMillis()

                when (resolution) {
                    ConflictResolution.USE_CLOUD -> {
                        val nextLocalVersion = maxOf(
                            existingLocal?.localVersion ?: 0L,
                            conflict.remoteRevision
                        ) + 1L
                        val resolvedEntity = TransactionEntity(
                            id = conflict.transactionId,
                            userId = userId,
                            type = conflict.remoteType,
                            amountMinor = conflict.remoteAmountMinor,
                            categoryId = conflict.remoteCategoryId,
                            title = conflict.remoteTitle,
                            description = conflict.remoteDescription,
                            paymentMethod = conflict.remotePaymentMethod,
                            transactionDate = conflict.remoteTransactionDate,
                            createdAt = conflict.remoteCreatedAt,
                            updatedAt = conflict.remoteUpdatedAt,
                            syncStatus = SyncStatus.SYNCED,
                            remoteRevision = conflict.remoteRevision,
                            localVersion = nextLocalVersion,
                            isDeleted = conflict.remoteIsDeleted,
                            deletedAt = conflict.remoteDeletedAt,
                            lastSyncedAt = now
                        )
                        transactionDao.upsert(resolvedEntity)
                        outboxDao.deleteAllForTransaction(userId, transactionId)
                        conflictDao.deleteForTransaction(userId, transactionId)
                        if (conflict.remoteIsDeleted) {
                            val attachments = receiptAttachmentDao.getAllByTransactionId(userId, transactionId)
                            attachments.forEach { attachmentFilesToDelete += it.relativeFilePath }
                            if (attachments.isNotEmpty()) {
                                receiptAttachmentDao.deleteByTransactionId(userId, transactionId)
                            }
                        }
                    }

                    ConflictResolution.KEEP_LOCAL -> {
                        val local = existingLocal
                            ?: throw IllegalStateException("Local transaction record is missing.")
                        val nextLocalVersion = local.localVersion + 1L
                        val opType = if (local.isDeleted) {
                            OutboxOperationType.DELETE
                        } else {
                            OutboxOperationType.UPSERT
                        }
                        val refreshed = local.copy(
                            remoteRevision = conflict.remoteRevision,
                            localVersion = nextLocalVersion,
                            syncStatus = SyncStatus.PENDING,
                            updatedAt = now
                        )
                        transactionDao.upsert(refreshed)
                        outboxDao.deleteAllForTransaction(userId, transactionId)
                        outboxDao.upsert(
                            OutboxEntity(
                                operationId = UUID.randomUUID().toString(),
                                userId = userId,
                                transactionId = transactionId,
                                operationType = opType,
                                localVersion = nextLocalVersion,
                                baseRemoteRevision = conflict.remoteRevision,
                                payload = OutboxPayloadSerializer.encodeEntity(refreshed),
                                createdAt = now
                            )
                        )
                        conflictDao.deleteForTransaction(userId, transactionId)
                        shouldScheduleSync = true
                    }
                }
            }
            attachmentFilesToDelete.forEach { relPath ->
                receiptFileDataSource.deleteAttachmentFile(userId, relPath)
            }
            if (shouldScheduleSync) {
                syncScheduler.scheduleUserSync(userId)
            }
            syncMetadataStore.clearError(userId)
            Result.success(Unit)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(t)
        }
    }

    private suspend fun pushPendingOperations(userId: String): Result<Unit> {
        var safetyPasses = 0
        while (safetyPasses < MAX_OUTBOX_PASSES) {
            safetyPasses++
            val pendingBatch = outboxDao.getAllForUser(userId)
            if (pendingBatch.isEmpty()) return Result.success(Unit)

            for (operation in pendingBatch) {
                ensureVerifiedActiveUser(userId).onFailure { return Result.failure(it) }

                val txSnapshot = buildTransactionSnapshot(operation)
                if (txSnapshot == null) {
                    outboxDao.deleteByOperationId(operation.operationId)
                    continue
                }

                outboxDao.setInProgress(operation.operationId, true)
                transactionDao.updateSyncStatusForUser(userId, operation.transactionId, SyncStatus.SYNCING)

                val outcome = try {
                    remoteDataSource.applyMutation(
                        userId = userId,
                        operationId = operation.operationId,
                        transaction = txSnapshot,
                        operationType = operation.operationType,
                        baseRemoteRevision = operation.baseRemoteRevision
                    )
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    val errMsg = t.message ?: "Sync failed."
                    outboxDao.recordFailure(
                        operationId = operation.operationId,
                        retryCount = operation.retryCount + 1,
                        lastError = errMsg
                    )
                    val currentLocal = transactionDao.getByIdIncludingDeletedForUser(userId, operation.transactionId)
                    if (currentLocal != null && currentLocal.localVersion == operation.localVersion) {
                        transactionDao.updateSyncStatusForUser(userId, operation.transactionId, SyncStatus.FAILED)
                    } else {
                        transactionDao.updateSyncStatusForUser(userId, operation.transactionId, SyncStatus.PENDING)
                    }
                    syncMetadataStore.recordFailure(userId, errMsg)
                    return Result.failure(t)
                }

                reconcilePushOutcome(
                    userId = userId,
                    operation = operation,
                    outcome = outcome
                )
            }
        }
        return Result.success(Unit)
    }

    private suspend fun reconcilePushOutcome(
        userId: String,
        operation: OutboxEntity,
        outcome: RemoteMutationOutcome
    ) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            when (outcome) {
                is RemoteMutationOutcome.Committed -> {
                    acknowledgeMutationSuccess(
                        userId = userId,
                        operation = operation,
                        confirmedRevision = outcome.newRevision,
                        syncedAt = now
                    )
                }

                is RemoteMutationOutcome.AlreadyApplied -> {
                    acknowledgeMutationSuccess(
                        userId = userId,
                        operation = operation,
                        confirmedRevision = outcome.resultingRevision,
                        syncedAt = now
                    )
                }

                is RemoteMutationOutcome.Conflict -> {
                    outboxDao.deleteByOperationId(operation.operationId)
                    transactionDao.updateSyncStatusForUser(
                        userId = userId,
                        id = operation.transactionId,
                        syncStatus = SyncStatus.CONFLICT
                    )
                    conflictDao.upsert(
                        RemoteTransactionMapper.toConflictEntity(
                            remote = outcome.latestRemote,
                            detectedAt = now
                        )
                    )
                }
            }
        }
    }

    private suspend fun acknowledgeMutationSuccess(
        userId: String,
        operation: OutboxEntity,
        confirmedRevision: Long,
        syncedAt: Long
    ) {
        outboxDao.deleteByOperationId(operation.operationId)
        outboxDao.updateBaseRemoteRevisionForTransaction(
            userId = userId,
            transactionId = operation.transactionId,
            baseRemoteRevision = confirmedRevision
        )
        val latestLocal = transactionDao.getByIdIncludingDeletedForUser(userId, operation.transactionId)
        if (latestLocal != null) {
            // Never mark a newer local edit SYNCED when an earlier in-flight operation finishes.
            val nextStatus = if (latestLocal.localVersion > operation.localVersion) {
                SyncStatus.PENDING
            } else {
                SyncStatus.SYNCED
            }
            transactionDao.updateSyncMetadataForUser(
                userId = userId,
                id = operation.transactionId,
                syncStatus = nextStatus,
                remoteRevision = confirmedRevision,
                lastSyncedAt = syncedAt
            )
        }
    }

    private suspend fun pullAndReconcile(userId: String): Result<Unit> {
        var cursor: Any? = null
        var pageCount = 0
        while (pageCount < MAX_PULL_PAGES) {
            pageCount++
            ensureVerifiedActiveUser(userId).onFailure { return Result.failure(it) }

            val page = try {
                remoteDataSource.fetchTransactionsPage(
                    userId = userId,
                    pageSize = PULL_PAGE_SIZE,
                    cursor = cursor
                )
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                syncMetadataStore.recordFailure(userId, t.message ?: "Unable to fetch cloud transactions.")
                return Result.failure(t)
            }

            ensureVerifiedActiveUser(userId).onFailure { return Result.failure(it) }

            val now = System.currentTimeMillis()
            val tombstoneAttachmentPaths = mutableListOf<String>()
            database.withTransaction {
                categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))

                for (remote in page.transactions) {
                    val local = transactionDao.getByIdIncludingDeletedForUser(userId, remote.id)
                    val hasPendingOutbox = outboxDao.hasOperationsForTransaction(userId, remote.id)

                    when {
                        local == null -> {
                            transactionDao.upsert(
                                TransactionEntity(
                                    id = remote.id,
                                    userId = userId,
                                    type = remote.type,
                                    amountMinor = remote.amountMinor,
                                    categoryId = remote.categoryId,
                                    title = remote.title,
                                    description = remote.description,
                                    paymentMethod = remote.paymentMethod,
                                    transactionDate = remote.transactionDate,
                                    createdAt = remote.createdAt,
                                    updatedAt = remote.updatedAt,
                                    syncStatus = SyncStatus.SYNCED,
                                    remoteRevision = remote.revision,
                                    localVersion = remote.revision.coerceAtLeast(1L),
                                    isDeleted = remote.isDeleted,
                                    deletedAt = remote.deletedAt,
                                    lastSyncedAt = now
                                )
                            )
                        }

                        local.syncStatus == SyncStatus.CONFLICT -> {
                            conflictDao.upsert(
                                RemoteTransactionMapper.toConflictEntity(remote, now)
                            )
                        }

                        hasPendingOutbox || local.syncStatus != SyncStatus.SYNCED -> {
                            if (remote.revision > local.remoteRevision) {
                                outboxDao.deleteIdleForTransaction(userId, remote.id)
                                transactionDao.updateSyncStatusForUser(userId, remote.id, SyncStatus.CONFLICT)
                                conflictDao.upsert(
                                    RemoteTransactionMapper.toConflictEntity(remote, now)
                                )
                            }
                        }

                        remote.revision > local.remoteRevision -> {
                            transactionDao.upsert(
                                TransactionEntity(
                                    id = remote.id,
                                    userId = userId,
                                    type = remote.type,
                                    amountMinor = remote.amountMinor,
                                    categoryId = remote.categoryId,
                                    title = remote.title,
                                    description = remote.description,
                                    paymentMethod = remote.paymentMethod,
                                    transactionDate = remote.transactionDate,
                                    createdAt = remote.createdAt,
                                    updatedAt = remote.updatedAt,
                                    syncStatus = SyncStatus.SYNCED,
                                    remoteRevision = remote.revision,
                                    localVersion = maxOf(local.localVersion, remote.revision),
                                    isDeleted = remote.isDeleted,
                                    deletedAt = remote.deletedAt,
                                    lastSyncedAt = now
                                )
                            )
                            if (remote.isDeleted) {
                                val attachments = receiptAttachmentDao.getAllByTransactionId(userId, remote.id)
                                attachments.forEach { tombstoneAttachmentPaths += it.relativeFilePath }
                                if (attachments.isNotEmpty()) {
                                    receiptAttachmentDao.deleteByTransactionId(userId, remote.id)
                                }
                            }
                        }

                        else -> {
                            transactionDao.updateSyncMetadataForUser(
                                userId = userId,
                                id = remote.id,
                                syncStatus = SyncStatus.SYNCED,
                                remoteRevision = local.remoteRevision,
                                lastSyncedAt = now
                            )
                        }
                    }
                }
            }

            cursor = page.nextCursor
            tombstoneAttachmentPaths.forEach { relPath ->
                receiptFileDataSource.deleteAttachmentFile(userId, relPath)
            }
            if (cursor == null) break
        }
        return Result.success(Unit)
    }

    private suspend fun buildTransactionSnapshot(operation: OutboxEntity): Transaction? {
        val decoded = OutboxPayloadSerializer.decode(operation.payload)
        if (decoded != null) {
            val parsedDate = OutboxPayloadSerializer.parseDate(decoded.transactionDate)
            if (parsedDate != null) {
                return Transaction(
                    id = decoded.id,
                    userId = decoded.userId,
                    type = OutboxPayloadSerializer.parseType(decoded.type),
                    amountMinor = decoded.amountMinor,
                    categoryId = decoded.categoryId,
                    title = decoded.title,
                    description = decoded.description,
                    paymentMethod = decoded.paymentMethod,
                    transactionDate = parsedDate,
                    createdAt = decoded.createdAt,
                    updatedAt = decoded.updatedAt,
                    isDeleted = decoded.isDeleted,
                    deletedAt = decoded.deletedAt
                )
            }
        }
        return transactionDao.getByIdIncludingDeletedForUser(
            userId = operation.userId,
            id = operation.transactionId
        )?.let(TransactionMapper::toDomain)
    }

    private fun ensureVerifiedActiveUser(expectedUserId: String): Result<Unit> {
        val current = authRepository.currentUser()
        if (current == null || !current.isEmailVerified || current.uid != expectedUserId) {
            return Result.failure(
                AuthFailureException(
                    message = "Synchronization paused because the active verified session changed.",
                    isRequiresReauth = true
                )
            )
        }
        return Result.success(Unit)
    }

    private companion object {
        const val PULL_PAGE_SIZE = 200
        const val MAX_PULL_PAGES = 100
        const val MAX_OUTBOX_PASSES = 10
    }
}
