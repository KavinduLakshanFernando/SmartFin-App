package com.example.smartfin_app.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Persistence contract for onboarding completion state.
 */
interface OnboardingRepository {
    fun isOnboardingCompleted(): Flow<Boolean>
    suspend fun setOnboardingCompleted()
}
