package com.example.smartfin_app.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.smartfin_app.domain.repository.SyncScheduler
import com.example.smartfin_app.worker.TransactionSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SyncScheduler {

    override fun scheduleUserSync(userId: String) {
        if (userId.isBlank()) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<TransactionSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .setInputData(workDataOf(TransactionSyncWorker.KEY_USER_ID to userId))
            .addTag(uniqueWorkName(userId))
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName(userId),
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )
        }
    }

    override fun cancelUserSync(userId: String) {
        if (userId.isBlank()) return
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(userId))
        }
    }

    companion object {
        fun uniqueWorkName(userId: String): String = "smartfin_sync_$userId"
    }
}
