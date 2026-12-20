package com.example.smartfin_app.presentation.screens.auth

import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.usecase.auth.CheckEmailVerificationUseCase
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.sync.ManageUserSyncSessionUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeOnboardingRepository
import com.example.smartfin_app.testutil.FakeSyncScheduler
import com.example.smartfin_app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthSessionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val onboardingRepository = FakeOnboardingRepository(initialCompleted = false)
    private val syncScheduler = FakeSyncScheduler()

    private fun createViewModel(): AuthSessionViewModel {
        return AuthSessionViewModel(
            observeAuthStateUseCase = ObserveAuthStateUseCase(repository),
            checkEmailVerificationUseCase = CheckEmailVerificationUseCase(repository),
            logoutUseCase = LogoutUseCase(repository),
            onboardingRepository = onboardingRepository,
            manageUserSyncSessionUseCase = ManageUserSyncSessionUseCase(syncScheduler)
        )
    }

    @Test
    fun startup_withNoUser_emitsUnauthenticated() = runTest {
        repository.setCurrentUser(null)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(AuthSessionState.Unauthenticated, viewModel.sessionState.value)
        assertEquals(false, viewModel.onboardingCompleted.value)
    }

    @Test
    fun startup_withVerifiedCachedUser_restoresAuthenticatedVerified() = runTest {
        val verified = AuthUser("u1", "verified@smartfin.lk", "Alex", isEmailVerified = true)
        repository.setCurrentUser(verified)
        repository.nextReloadResult = Result.success(verified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(AuthSessionState.AuthenticatedVerified(verified), viewModel.sessionState.value)
        assertEquals(listOf("u1"), syncScheduler.scheduledUserIds)
    }

    @Test
    fun startup_withUnverifiedCachedUser_restoresAuthenticatedUnverified() = runTest {
        val unverified = AuthUser("u2", "unverified@smartfin.lk", "Alex", isEmailVerified = false)
        repository.setCurrentUser(unverified)
        repository.nextReloadResult = Result.success(unverified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(
            AuthSessionState.AuthenticatedUnverified(unverified),
            viewModel.sessionState.value
        )
    }

    @Test
    fun startup_temporaryNetworkError_preservesSessionAsRecoverableErrorInsteadOfLogout() = runTest {
        val verified = AuthUser("u1", "verified@smartfin.lk", "Alex", isEmailVerified = true)
        repository.setCurrentUser(verified)
        repository.nextReloadResult = Result.failure(
            AuthFailureException("Unable to connect right now.", isNetworkError = true)
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.sessionState.value
        assertTrue(state is AuthSessionState.RecoverableError)
        assertEquals(verified, (state as AuthSessionState.RecoverableError).lastKnownUser)

        repository.nextReloadResult = Result.success(verified)
        viewModel.retrySessionRestore()
        advanceUntilIdle()

        assertEquals(AuthSessionState.AuthenticatedVerified(verified), viewModel.sessionState.value)
        assertEquals(listOf("u1"), syncScheduler.scheduledUserIds)
    }

    @Test
    fun signOut_transitionsToUnauthenticated() = runTest {
        val verified = AuthUser("u1", "verified@smartfin.lk", "Alex", isEmailVerified = true)
        repository.setCurrentUser(verified)
        repository.nextReloadResult = Result.success(verified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.signOut()
        advanceUntilIdle()

        assertEquals(1, repository.logoutCallCount)
        assertEquals(AuthSessionState.Unauthenticated, viewModel.sessionState.value)
        assertEquals(listOf("u1"), syncScheduler.cancelledUserIds)
    }

    @Test
    fun completeOnboarding_persistsCompletion() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertFalse(viewModel.onboardingCompleted.value == true)

        viewModel.completeOnboarding()
        advanceUntilIdle()

        assertEquals(1, onboardingRepository.setCompletedCallCount)
        assertEquals(true, viewModel.onboardingCompleted.value)
    }
}
