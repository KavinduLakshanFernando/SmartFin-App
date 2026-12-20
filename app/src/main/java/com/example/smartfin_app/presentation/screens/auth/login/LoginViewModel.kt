package com.example.smartfin_app.presentation.screens.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

sealed interface LoginAction {
    data class EmailChanged(val value: String) : LoginAction
    data class PasswordChanged(val value: String) : LoginAction
    data object Submit : LoginAction
    data object DismissError : LoginAction
}

sealed interface LoginNavigationEvent {
    data class NavigateToDashboard(val user: AuthUser) : LoginNavigationEvent
    data class NavigateToEmailVerification(val user: AuthUser) : LoginNavigationEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginNavigationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        email = action.value,
                        emailError = null,
                        generalError = null
                    )
                }
            }

            is LoginAction.PasswordChanged -> {
                _uiState.update {
                    it.copy(
                        password = action.value,
                        passwordError = null,
                        generalError = null
                    )
                }
            }

            LoginAction.DismissError -> {
                _uiState.update { it.copy(generalError = null) }
            }

            LoginAction.Submit -> submitLogin()
        }
    }

    private fun submitLogin() {
        val current = _uiState.value
        if (current.isLoading) return

        val emailError = AuthValidator.validateEmail(current.email)
        val passwordError = AuthValidator.validateLoginPassword(current.password)

        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    generalError = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = loginUseCase(current.email, current.password)
            result.onSuccess { user ->
                _uiState.update { it.copy(isLoading = false, password = "") }
                if (user.isEmailVerified) {
                    _events.send(LoginNavigationEvent.NavigateToDashboard(user))
                } else {
                    _events.send(LoginNavigationEvent.NavigateToEmailVerification(user))
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = throwable.message
                            ?: "Unable to sign in. Please try again."
                    )
                }
            }
        }
    }
}
