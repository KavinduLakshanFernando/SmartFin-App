package com.example.smartfin_app.data.repository

import com.example.smartfin_app.data.local.OnboardingPreferencesDataSource
import com.example.smartfin_app.domain.repository.OnboardingRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class OnboardingRepositoryImpl @Inject constructor(
    private val onboardingPreferencesDataSource: OnboardingPreferencesDataSource
) : OnboardingRepository {

    override fun isOnboardingCompleted(): Flow<Boolean> =
        onboardingPreferencesDataSource.isOnboardingCompleted()

    override suspend fun setOnboardingCompleted() {
        onboardingPreferencesDataSource.setOnboardingCompleted()
    }
}
