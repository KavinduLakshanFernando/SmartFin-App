package com.example.smartfin_app.domain.repository

/**
 * Schedules and cancels per-user background transaction synchronization.
 */
interface SyncScheduler {
    fun scheduleUserSync(userId: String)
    fun cancelUserSync(userId: String)
}
