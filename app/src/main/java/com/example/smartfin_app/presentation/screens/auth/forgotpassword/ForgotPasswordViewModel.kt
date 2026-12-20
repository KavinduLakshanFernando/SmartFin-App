package com.example.smartfin_app.presentation.screens.auth.forgotpassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.usecase.auth.ResetPasswordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val generalError: String? = null,
    val confirmationMessage: String? = null,
    val isLoading: Boolean = false
)

sealed interface ForgotPasswordAction {
    data class EmailChanged(val value: String) : ForgotPasswordAction
    data object Submit : ForgotPasswordAction
}

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val resetPasswordUseCase: ResetPasswordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onAction(action: ForgotPasswordAction) {
        when (action) {
            is ForgotPasswordAction.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        email = action.value,
                        emailError = null,
                        generalError = null,
                        confirmationMessage = null
                    )
                }
            }

            ForgotPasswordAction.Submit -> submitReset()
        }
    }

    private fun submitReset() {
        val current = _uiState.value
        if (current.isLoading) return

        val emailError = AuthValidator.validateEmail(current.email)
        if (emailError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    generalError = null,
                    confirmationMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    generalError = null,
                    confirmationMessage = null
                )
            }
            val result = resetPasswordUseCase(current.email)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        confirmationMessage = GENERIC_CONFIRMATION_MESSAGE
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = throwable.message
                            ?: "Unable to send password reset email. Please try again."
                    )
                }
            }
        }
    }

    companion object {
        const val GENERIC_CONFIRMATION_MESSAGE =
            "If an account exists for that email address, a password reset link has been sent. " +
                "Please check your inbox and spam folder."
    }
}
