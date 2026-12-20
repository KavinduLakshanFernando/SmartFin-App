package com.example.smartfin_app.presentation.screens.auth.emailverification

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.usecase.auth.CheckEmailVerificationUseCase
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.auth.SendVerificationEmailUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmailVerificationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    private fun createViewModel(): EmailVerificationViewModel {
        return EmailVerificationViewModel(
            observeAuthStateUseCase = ObserveAuthStateUseCase(repository),
            checkEmailVerificationUseCase = CheckEmailVerificationUseCase(repository),
            sendVerificationEmailUseCase = SendVerificationEmailUseCase(repository),
            logoutUseCase = LogoutUseCase(repository)
        )
    }

    @Test
    fun checkVerification_whenVerified_navigatesToDashboard() = runTest {
        val unverified = AuthUser("u1", "user@smartfin.lk", "Alex", isEmailVerified = false)
        val verified = unverified.copy(isEmailVerified = true)
        repository.setCurrentUser(unverified)
        repository.nextReloadResult = Result.success(verified)

        val viewModel = createViewModel()
        viewModel.onAction(EmailVerificationAction.CheckVerification)
        advanceUntilIdle()

        assertEquals(1, repository.reloadCallCount)
        assertEquals(
            EmailVerificationNavigationEvent.NavigateToDashboard(verified),
            viewModel.events.first()
        )
    }

    @Test
    fun checkVerification_whenUnverified_showsStatusMessage() = runTest {
        val unverified = AuthUser("u1", "user@smartfin.lk", "Alex", isEmailVerified = false)
        repository.setCurrentUser(unverified)
        repository.nextReloadResult = Result.success(unverified)

        val viewModel = createViewModel()
        viewModel.onAction(EmailVerificationAction.CheckVerification)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.statusMessage)
    }

    @Test
    fun resendVerificationEmail_startsSixtySecondCooldownAndBlocksDuplicates() = runTest {
        val unverified = AuthUser("u1", "user@smartfin.lk", "Alex", isEmailVerified = false)
        repository.setCurrentUser(unverified)

        val viewModel = createViewModel()
        viewModel.onAction(EmailVerificationAction.ResendVerificationEmail)
        runCurrent()

        assertEquals(1, repository.sendVerificationCallCount)
        assertEquals(
            EmailVerificationViewModel.RESEND_COOLDOWN_SECONDS,
            viewModel.uiState.value.cooldownSecondsRemaining
        )

        // Duplicate tap during cooldown should be ignored.
        viewModel.onAction(EmailVerificationAction.ResendVerificationEmail)
        runCurrent()
        assertEquals(1, repository.sendVerificationCallCount)

        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(0, viewModel.uiState.value.cooldownSecondsRemaining)
    }

    @Test
    fun signOut_logsOutAndNavigatesToLogin() = runTest {
        val unverified = AuthUser("u1", "user@smartfin.lk", "Alex", isEmailVerified = false)
        repository.setCurrentUser(unverified)

        val viewModel = createViewModel()
        viewModel.onAction(EmailVerificationAction.SignOut)
        advanceUntilIdle()

        assertEquals(1, repository.logoutCallCount)
        assertEquals(
            EmailVerificationNavigationEvent.NavigateToLogin,
            viewModel.events.first()
        )
    }
}
