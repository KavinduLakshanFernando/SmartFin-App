package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Test-only fake [OnboardingRepository] for JVM unit tests.
 */
class FakeOnboardingRepository(
    initialCompleted: Boolean = false
) : OnboardingRepository {

    private val completed = MutableStateFlow(initialCompleted)

    var setCompletedCallCount = 0
        private set

    override fun isOnboardingCompleted(): Flow<Boolean> = completed.asStateFlow()

    override suspend fun setOnboardingCompleted() {
        setCompletedCallCount++
        completed.value = true
    }
}
