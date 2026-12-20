package com.example.smartfin_app.domain.model

import java.time.LocalDate

enum class SyncStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED,
    CONFLICT
}

enum class OutboxOperationType {
    UPSERT,
    DELETE
}

enum class SyncOverallStatus {
    IDLE_UNCONFIGURED,
    OFFLINE,
    SYNCING,
    PENDING,
    SYNCED,
    FAILED,
    CONFLICT
}

enum class ConflictResolution {
    USE_CLOUD,
    KEEP_LOCAL
}

/**
 * Pure domain snapshot of a validated remote transaction fetched from Cloud Firestore.
 */
data class RemoteTransaction(
    val id: String,
    val userId: String,
    val type: TransactionType,
    val amountMinor: Long,
    val categoryId: String,
    val title: String,
    val description: String?,
    val paymentMethod: String?,
    val transactionDate: LocalDate,
    val createdAt: Long,
    val updatedAt: Long,
    val revision: Long,
    val serverUpdatedAt: Long,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val lastMutationId: String
)

data class TransactionConflict(
    val transactionId: String,
    val userId: String,
    val localTransaction: Transaction,
    val remoteTransaction: RemoteTransaction,
    val detectedAt: Long
)

data class SyncOverviewState(
    val status: SyncOverallStatus = SyncOverallStatus.IDLE_UNCONFIGURED,
    val isFirebaseConfigured: Boolean = false,
    val isOnline: Boolean = false,
    val lastSyncedAt: Long? = null,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val conflictCount: Int = 0,
    val conflicts: List<TransactionConflict> = emptyList(),
    val lastErrorMessage: String? = null,
    val isManualSyncInProgress: Boolean = false
)
