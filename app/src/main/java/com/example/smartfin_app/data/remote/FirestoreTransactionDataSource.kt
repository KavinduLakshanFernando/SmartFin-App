package com.example.smartfin_app.data.remote

import com.example.smartfin_app.data.mapper.RemoteTransactionMapper
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.RemoteTransaction
import com.example.smartfin_app.domain.model.Transaction
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

@Singleton
class FirestoreTransactionDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) : RemoteTransactionDataSource {

    override fun isConfigured(): Boolean = firestore != null

    override suspend fun applyMutation(
        userId: String,
        operationId: String,
        transaction: Transaction,
        operationType: OutboxOperationType,
        baseRemoteRevision: Long
    ): RemoteMutationOutcome {
        val db = firestore ?: throw IllegalStateException("Firebase Cloud Firestore is not configured.")
        val now = System.currentTimeMillis()
        val userDocRef = db.collection(COLLECTION_USERS).document(userId)
        val txDocRef = userDocRef.collection(COLLECTION_TRANSACTIONS).document(transaction.id)
        val opDocRef = userDocRef.collection(COLLECTION_SYNC_OPERATIONS).document(operationId)

        return try {
            db.runTransaction { fsTx ->
                val opSnapshot = fsTx.get(opDocRef)
                if (opSnapshot.exists()) {
                    val existingRev = opSnapshot.getLong("resultingRevision") ?: baseRemoteRevision.coerceAtLeast(1L)
                    return@runTransaction RemoteMutationOutcome.AlreadyApplied(
                        resultingRevision = existingRev,
                        serverTimestampMillis = now
                    )
                }

                val txSnapshot = fsTx.get(txDocRef)
                val remoteRev = txSnapshot.getLong("revision") ?: 0L

                if (txSnapshot.exists()) {
                    val existingRemote = snapshotToRemote(userId, txSnapshot)
                    val remoteDeleted = txSnapshot.getBoolean("isDeleted") ?: false
                    val revisionMismatch = remoteRev != baseRemoteRevision
                    val resurrectAttempt = remoteDeleted && operationType == OutboxOperationType.UPSERT

                    if (revisionMismatch || resurrectAttempt) {
                        if (existingRemote != null) {
                            return@runTransaction RemoteMutationOutcome.Conflict(existingRemote)
                        }
                        throw IllegalStateException("Remote transaction conflict detected.")
                    }
                } else if (baseRemoteRevision > 0L) {
                    throw IllegalStateException("Expected remote revision $baseRemoteRevision but document is missing.")
                }

                val nextRevision = if (txSnapshot.exists()) remoteRev + 1L else 1L
                val isDeleted = operationType == OutboxOperationType.DELETE
                val deletedAt = if (isDeleted) (transaction.deletedAt ?: transaction.updatedAt) else null

                val txData = hashMapOf<String, Any?>(
                    "id" to transaction.id,
                    "userId" to userId,
                    "type" to transaction.type.name,
                    "amountMinor" to transaction.amountMinor,
                    "categoryId" to transaction.categoryId,
                    "title" to transaction.title,
                    "description" to transaction.description,
                    "paymentMethod" to transaction.paymentMethod,
                    "transactionDate" to transaction.transactionDate.toString(),
                    "createdAt" to transaction.createdAt,
                    "updatedAt" to transaction.updatedAt,
                    "revision" to nextRevision,
                    "serverUpdatedAt" to FieldValue.serverTimestamp(),
                    "isDeleted" to isDeleted,
                    "deletedAt" to deletedAt,
                    "lastMutationId" to operationId
                )

                val opReceipt = hashMapOf<String, Any>(
                    "operationId" to operationId,
                    "userId" to userId,
                    "transactionId" to transaction.id,
                    "operationType" to operationType.name,
                    "resultingRevision" to nextRevision,
                    "serverTime" to FieldValue.serverTimestamp()
                )

                val userHeader = hashMapOf<String, Any>(
                    "uid" to userId,
                    "lastSyncedAt" to FieldValue.serverTimestamp()
                )

                fsTx.set(userDocRef, userHeader, SetOptions.merge())
                fsTx.set(txDocRef, txData)
                fsTx.set(opDocRef, opReceipt)

                RemoteMutationOutcome.Committed(
                    newRevision = nextRevision,
                    serverTimestampMillis = now
                )
            }.await()
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            throw mapFirestoreError(t)
        }
    }

    override suspend fun fetchTransactionsPage(
        userId: String,
        pageSize: Int,
        cursor: Any?
    ): RemoteTransactionPage {
        val db = firestore ?: throw IllegalStateException("Firebase Cloud Firestore is not configured.")
        return try {
            var query = db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(COLLECTION_TRANSACTIONS)
                .orderBy(FieldPath.documentId())
                .limit(pageSize.toLong())

            val cursorSnapshot = cursor as? DocumentSnapshot
            if (cursorSnapshot != null) {
                query = query.startAfter(cursorSnapshot)
            }

            // Always read from server so local Firestore memory cache is never treated as confirmed.
            val snapshot = query.get(Source.SERVER).await()
            val validList = mutableListOf<RemoteTransaction>()
            var rejected = 0

            for (doc in snapshot.documents) {
                val parsed = snapshotToRemote(userId, doc)
                if (parsed != null) {
                    validList += parsed
                } else {
                    rejected++
                }
            }

            val nextCursor = if (snapshot.documents.size >= pageSize) {
                snapshot.documents.lastOrNull()
            } else {
                null
            }

            RemoteTransactionPage(
                transactions = validList,
                rejectedCount = rejected,
                nextCursor = nextCursor
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            throw mapFirestoreError(t)
        }
    }

    private fun snapshotToRemote(
        expectedUserId: String,
        snapshot: DocumentSnapshot
    ): RemoteTransaction? {
        val data = snapshot.data ?: return null
        val serverMillis = when (val ts = data["serverUpdatedAt"]) {
            is Timestamp -> ts.toDate().time
            is Number -> ts.toLong()
            else -> (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        }
        return RemoteTransactionMapper.parseAndValidate(
            expectedUserId = expectedUserId,
            documentId = snapshot.id,
            fields = data,
            resolvedServerTimestampMillis = serverMillis
        )
    }

    private fun mapFirestoreError(throwable: Throwable): Throwable {
        if (throwable is FirebaseFirestoreException) {
            return when (throwable.code) {
                FirebaseFirestoreException.Code.UNAUTHENTICATED,
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthFailureException(
                    message = "Cloud sync requires a verified signed-in session.",
                    isRequiresReauth = true,
                    cause = throwable
                )

                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> IllegalStateException(
                    "Unable to reach cloud sync service. Changes remain saved locally.",
                    throwable
                )

                else -> IllegalStateException(
                    "Synchronization encountered a temporary error. Changes remain saved locally.",
                    throwable
                )
            }
        }
        return IllegalStateException(
            "Synchronization encountered a temporary error. Changes remain saved locally.",
            throwable
        )
    }

    private companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_TRANSACTIONS = "transactions"
        const val COLLECTION_SYNC_OPERATIONS = "syncOperations"
    }
}
