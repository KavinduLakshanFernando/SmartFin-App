package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.repository.SyncScheduler

class FakeSyncScheduler : SyncScheduler {
    val scheduledUserIds = mutableListOf<String>()
    val cancelledUserIds = mutableListOf<String>()

    override fun scheduleUserSync(userId: String) {
        scheduledUserIds += userId
    }

    override fun cancelUserSync(userId: String) {
        cancelledUserIds += userId
    }
}
