package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.SyncOverviewState
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    fun observeSyncOverview(userId: String?): Flow<SyncOverviewState>
    suspend fun syncForUser(userId: String): Result<Unit>
    suspend fun resolveConflict(
        userId: String,
        transactionId: String,
        resolution: ConflictResolution
    ): Result<Unit>
}
