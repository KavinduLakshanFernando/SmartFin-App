package com.example.smartfin_app.domain.usecase.sync

import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.SyncRepository
import com.example.smartfin_app.domain.repository.SyncScheduler
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class ObserveSyncOverviewUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<SyncOverviewState> {
        return authRepository.observeAuthState()
            .map { user -> if (user?.isEmailVerified == true) user.uid else null }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                syncRepository.observeSyncOverview(uid)
            }
    }
}

class TriggerManualSyncUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val currentUser = authRepository.currentUser()
        if (currentUser == null || !currentUser.isEmailVerified) {
            return Result.failure(IllegalStateException("Verified account required for synchronization."))
        }
        return syncRepository.syncForUser(currentUser.uid)
    }
}

class ResolveTransactionConflictUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) {
    suspend operator fun invoke(
        transactionId: String,
        resolution: ConflictResolution
    ): Result<Unit> {
        val currentUser = authRepository.currentUser()
        if (currentUser == null || !currentUser.isEmailVerified) {
            return Result.failure(IllegalStateException("Verified account required to resolve conflicts."))
        }
        return syncRepository.resolveConflict(
            userId = currentUser.uid,
            transactionId = transactionId,
            resolution = resolution
        )
    }
}

class ManageUserSyncSessionUseCase @Inject constructor(
    private val syncScheduler: SyncScheduler
) {
    fun onVerifiedSessionActive(userId: String) {
        syncScheduler.scheduleUserSync(userId)
    }

    fun onSessionCleared(previousUserId: String) {
        syncScheduler.cancelUserSync(previousUserId)
    }
}
