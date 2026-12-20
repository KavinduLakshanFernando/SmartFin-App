package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.SyncOverallStatus
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeSyncRepository : SyncRepository {

    val syncState = MutableStateFlow(
        SyncOverviewState(
            status = SyncOverallStatus.SYNCED,
            isFirebaseConfigured = true,
            isOnline = true
        )
    )

    val syncedUserIds = mutableListOf<String>()
    val resolvedConflicts = mutableListOf<Pair<String, ConflictResolution>>()
    var nextSyncResult: Result<Unit> = Result.success(Unit)
    var nextResolveResult: Result<Unit> = Result.success(Unit)

    override fun observeSyncOverview(userId: String?): Flow<SyncOverviewState> {
        return syncState.map { current ->
            if (userId == null) {
                current.copy(pendingCount = 0, failedCount = 0, conflictCount = 0, conflicts = emptyList())
            } else {
                current
            }
        }
    }

    override suspend fun syncForUser(userId: String): Result<Unit> {
        syncedUserIds += userId
        return nextSyncResult
    }

    override suspend fun resolveConflict(
        userId: String,
        transactionId: String,
        resolution: ConflictResolution
    ): Result<Unit> {
        resolvedConflicts += transactionId to resolution
        return nextResolveResult
    }
}
