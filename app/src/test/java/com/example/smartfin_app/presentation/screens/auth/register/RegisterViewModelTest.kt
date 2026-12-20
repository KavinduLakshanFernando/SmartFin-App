package com.example.smartfin_app.presentation.screens.auth.register

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.usecase.auth.RegisterUseCase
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
class RegisterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel = RegisterViewModel(RegisterUseCase(repository))

    @Test
    fun submit_invalidFields_setsInlineErrorsAndDoesNotCallRepository() = runTest {
        viewModel.onAction(RegisterAction.FullNameChanged(""))
        viewModel.onAction(RegisterAction.EmailChanged("bad"))
        viewModel.onAction(RegisterAction.PasswordChanged("short"))
        viewModel.onAction(RegisterAction.ConfirmPasswordChanged("mismatch"))
        viewModel.onAction(RegisterAction.Submit)

        val state = viewModel.uiState.value
        assertNotNull(state.fullNameError)
        assertNotNull(state.emailError)
        assertNotNull(state.passwordError)
        assertNotNull(state.confirmPasswordError)
        assertEquals(0, repository.registerCallCount)
    }

    @Test
    fun submit_validInput_navigatesToEmailVerification() = runTest {
        val outcome = RegistrationOutcome(
            user = AuthUser("u1", "new@smartfin.lk", "Kavindu", isEmailVerified = false),
            verificationEmailSent = true
        )
        repository.nextRegisterResult = Result.success(outcome)

        viewModel.onAction(RegisterAction.FullNameChanged("Kavindu"))
        viewModel.onAction(RegisterAction.EmailChanged("new@smartfin.lk"))
        viewModel.onAction(RegisterAction.PasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.ConfirmPasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.Submit)
        advanceUntilIdle()

        assertEquals(1, repository.registerCallCount)
        assertEquals("", viewModel.uiState.value.password)
        assertEquals("", viewModel.uiState.value.confirmPassword)
        assertEquals(
            RegisterNavigationEvent.NavigateToEmailVerification(outcome),
            viewModel.events.first()
        )
    }

    @Test
    fun submit_partialEmailFailure_stillNavigatesToEmailVerificationWithNotice() = runTest {
        val partialOutcome = RegistrationOutcome(
            user = AuthUser("u1", "new@smartfin.lk", "Kavindu", isEmailVerified = false),
            verificationEmailSent = false,
            noticeMessage = "Account created, but we couldn't send the verification email yet. Tap Resend below."
        )
        repository.nextRegisterResult = Result.success(partialOutcome)

        viewModel.onAction(RegisterAction.FullNameChanged("Kavindu"))
        viewModel.onAction(RegisterAction.EmailChanged("new@smartfin.lk"))
        viewModel.onAction(RegisterAction.PasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.ConfirmPasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.Submit)
        advanceUntilIdle()

        val event = viewModel.events.first() as RegisterNavigationEvent.NavigateToEmailVerification
        assertFalse(event.outcome.verificationEmailSent)
        assertNotNull(event.outcome.noticeMessage)
    }

    @Test
    fun submit_whileLoading_preventsDuplicateAccountCreation() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.pendingGate = gate

        viewModel.onAction(RegisterAction.FullNameChanged("Kavindu"))
        viewModel.onAction(RegisterAction.EmailChanged("new@smartfin.lk"))
        viewModel.onAction(RegisterAction.PasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.ConfirmPasswordChanged("Password123"))
        viewModel.onAction(RegisterAction.Submit)
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        viewModel.onAction(RegisterAction.Submit)
        runCurrent()

        assertEquals(1, repository.registerCallCount)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
