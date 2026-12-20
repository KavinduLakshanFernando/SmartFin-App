package com.example.smartfin_app.presentation.screens.auth.login

import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.usecase.auth.LoginUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel = LoginViewModel(LoginUseCase(repository))

    @Test
    fun submit_invalidInput_showsInlineValidationAndSkipsRepository() = runTest {
        viewModel.onAction(LoginAction.EmailChanged("bad-email"))
        viewModel.onAction(LoginAction.PasswordChanged(""))
        viewModel.onAction(LoginAction.Submit)

        assertNotNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
        assertEquals(0, repository.loginCallCount)
    }

    @Test
    fun submit_verifiedUser_navigatesToDashboard() = runTest {
        val verified = AuthUser("u1", "user@smartfin.lk", "Alex", isEmailVerified = true)
        repository.nextLoginResult = Result.success(verified)

        viewModel.onAction(LoginAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(LoginAction.PasswordChanged("Password123"))
        viewModel.onAction(LoginAction.Submit)
        advanceUntilIdle()

        assertEquals(1, repository.loginCallCount)
        assertEquals("", viewModel.uiState.value.password)
        assertEquals(
            LoginNavigationEvent.NavigateToDashboard(verified),
            viewModel.events.first()
        )
    }

    @Test
    fun submit_unverifiedUser_navigatesToEmailVerification() = runTest {
        val unverified = AuthUser("u2", "user@smartfin.lk", "Alex", isEmailVerified = false)
        repository.nextLoginResult = Result.success(unverified)

        viewModel.onAction(LoginAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(LoginAction.PasswordChanged("Password123"))
        viewModel.onAction(LoginAction.Submit)
        advanceUntilIdle()

        assertEquals(
            LoginNavigationEvent.NavigateToEmailVerification(unverified),
            viewModel.events.first()
        )
    }

    @Test
    fun submit_failure_displaysUserFriendlyError() = runTest {
        repository.nextLoginResult = Result.failure(
            AuthFailureException("Invalid email or password.")
        )

        viewModel.onAction(LoginAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(LoginAction.PasswordChanged("WrongPass1"))
        viewModel.onAction(LoginAction.Submit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Invalid email or password.", viewModel.uiState.value.generalError)
    }

    @Test
    fun submit_whileLoading_preventsDuplicateSubmissions() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.pendingGate = gate

        viewModel.onAction(LoginAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(LoginAction.PasswordChanged("Password123"))
        viewModel.onAction(LoginAction.Submit)
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        viewModel.onAction(LoginAction.Submit)
        runCurrent()

        assertEquals(1, repository.loginCallCount)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
