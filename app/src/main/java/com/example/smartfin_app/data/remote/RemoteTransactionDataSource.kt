package com.example.smartfin_app.data.remote

import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.RemoteTransaction
import com.example.smartfin_app.domain.model.Transaction

sealed interface RemoteMutationOutcome {
    data class Committed(val newRevision: Long, val serverTimestampMillis: Long) : RemoteMutationOutcome
    data class AlreadyApplied(val resultingRevision: Long, val serverTimestampMillis: Long) : RemoteMutationOutcome
    data class Conflict(val latestRemote: RemoteTransaction) : RemoteMutationOutcome
}

data class RemoteTransactionPage(
    val transactions: List<RemoteTransaction>,
    val rejectedCount: Int,
    val nextCursor: Any?
)

interface RemoteTransactionDataSource {
    fun isConfigured(): Boolean

    suspend fun applyMutation(
        userId: String,
        operationId: String,
        transaction: Transaction,
        operationType: OutboxOperationType,
        baseRemoteRevision: Long
    ): RemoteMutationOutcome

    suspend fun fetchTransactionsPage(
        userId: String,
        pageSize: Int,
        cursor: Any?
    ): RemoteTransactionPage
}
