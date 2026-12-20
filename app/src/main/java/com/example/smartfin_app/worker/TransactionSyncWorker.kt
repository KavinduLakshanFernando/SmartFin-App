package com.example.smartfin_app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Background synchronization worker that pushes queued local Room outbox operations
 * and reconciles Firestore transactions for a single verified authenticated user.
 */
@HiltWorker
class TransactionSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val targetUserId = inputData.getString(KEY_USER_ID)?.trim()
        if (targetUserId.isNullOrEmpty()) {
            return Result.failure()
        }

        // Strict session isolation: never execute work for a different or unverified account.
        val activeUser = authRepository.currentUser()
        if (activeUser == null || !activeUser.isEmailVerified || activeUser.uid != targetUserId) {
            return Result.failure()
        }

        if (runAttemptCount >= MAX_RETRY_ATTEMPTS) {
            return Result.failure()
        }

        val syncResult = syncRepository.syncForUser(targetUserId)
        return syncResult.fold(
            onSuccess = { Result.success() },
            onFailure = { throwable ->
                when (throwable) {
                    is AuthFailureException -> Result.failure()
                    is IllegalStateException -> {
                        if (throwable.message?.contains("not configured", ignoreCase = true) == true) {
                            Result.failure()
                        } else {
                            Result.retry()
                        }
                    }

                    else -> Result.retry()
                }
            }
        )
    }

    companion object {
        const val KEY_USER_ID = "user_id"
        const val MAX_RETRY_ATTEMPTS = 5
    }
}
