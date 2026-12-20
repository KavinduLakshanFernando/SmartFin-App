package com.example.smartfin_app.presentation.screens.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.usecase.auth.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

sealed interface RegisterAction {
    data class FullNameChanged(val value: String) : RegisterAction
    data class EmailChanged(val value: String) : RegisterAction
    data class PasswordChanged(val value: String) : RegisterAction
    data class ConfirmPasswordChanged(val value: String) : RegisterAction
    data object Submit : RegisterAction
}

sealed interface RegisterNavigationEvent {
    data class NavigateToEmailVerification(val outcome: RegistrationOutcome) : RegisterNavigationEvent
}

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegisterNavigationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onAction(action: RegisterAction) {
        when (action) {
            is RegisterAction.FullNameChanged -> {
                _uiState.update {
                    it.copy(
                        fullName = action.value,
                        fullNameError = null,
                        generalError = null
                    )
                }
            }

            is RegisterAction.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        email = action.value,
                        emailError = null,
                        generalError = null
                    )
                }
            }

            is RegisterAction.PasswordChanged -> {
                _uiState.update {
                    it.copy(
                        password = action.value,
                        passwordError = null,
                        confirmPasswordError = null,
                        generalError = null
                    )
                }
            }

            is RegisterAction.ConfirmPasswordChanged -> {
                _uiState.update {
                    it.copy(
                        confirmPassword = action.value,
                        confirmPasswordError = null,
                        generalError = null
                    )
                }
            }

            RegisterAction.Submit -> submitRegistration()
        }
    }

    private fun submitRegistration() {
        val current = _uiState.value
        if (current.isLoading) return

        val fullNameError = AuthValidator.validateFullName(current.fullName)
        val emailError = AuthValidator.validateEmail(current.email)
        val passwordError = AuthValidator.validateRegistrationPassword(current.password)
        val confirmPasswordError = AuthValidator.validateConfirmPassword(
            password = current.password,
            confirmPassword = current.confirmPassword
        )

        if (
            fullNameError != null ||
            emailError != null ||
            passwordError != null ||
            confirmPasswordError != null
        ) {
            _uiState.update {
                it.copy(
                    fullNameError = fullNameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    generalError = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = registerUseCase(
                fullName = current.fullName,
                email = current.email,
                password = current.password,
                confirmPassword = current.confirmPassword
            )
            result.onSuccess { outcome ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        confirmPassword = ""
                    )
                }
                _events.send(RegisterNavigationEvent.NavigateToEmailVerification(outcome))
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = throwable.message
                            ?: "Unable to create your account. Please try again."
                    )
                }
            }
        }
    }
}
