package com.example.smartfin_app.presentation.screens.auth.forgotpassword

import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.usecase.auth.ResetPasswordUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel = ForgotPasswordViewModel(ResetPasswordUseCase(repository))

    @Test
    fun submit_invalidEmail_showsValidationError() = runTest {
        viewModel.onAction(ForgotPasswordAction.EmailChanged("invalid"))
        viewModel.onAction(ForgotPasswordAction.Submit)

        assertNotNull(viewModel.uiState.value.emailError)
        assertNull(viewModel.uiState.value.confirmationMessage)
        assertEquals(0, repository.resetCallCount)
    }

    @Test
    fun submit_validEmail_showsGenericConfirmationMessage() = runTest {
        viewModel.onAction(ForgotPasswordAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(ForgotPasswordAction.Submit)
        advanceUntilIdle()

        assertEquals(1, repository.resetCallCount)
        assertEquals(
            ForgotPasswordViewModel.GENERIC_CONFIRMATION_MESSAGE,
            viewModel.uiState.value.confirmationMessage
        )
    }

    @Test
    fun submit_networkFailure_showsErrorMessage() = runTest {
        repository.nextPasswordResetResult = Result.failure(
            AuthFailureException("Unable to connect right now.", isNetworkError = true)
        )

        viewModel.onAction(ForgotPasswordAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(ForgotPasswordAction.Submit)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.confirmationMessage)
        assertEquals("Unable to connect right now.", viewModel.uiState.value.generalError)
    }

    @Test
    fun submit_whileLoading_preventsDuplicateResetRequests() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.pendingGate = gate

        viewModel.onAction(ForgotPasswordAction.EmailChanged("user@smartfin.lk"))
        viewModel.onAction(ForgotPasswordAction.Submit)
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        viewModel.onAction(ForgotPasswordAction.Submit)
        runCurrent()

        assertEquals(1, repository.resetCallCount)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
