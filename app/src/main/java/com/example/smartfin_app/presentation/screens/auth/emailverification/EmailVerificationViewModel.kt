package com.example.smartfin_app.presentation.screens.auth.emailverification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.usecase.auth.CheckEmailVerificationUseCase
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.auth.SendVerificationEmailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmailVerificationUiState(
    val email: String = "",
    val isCheckingVerification: Boolean = false,
    val isResendingEmail: Boolean = false,
    val isSigningOut: Boolean = false,
    val cooldownSecondsRemaining: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface EmailVerificationAction {
    data object CheckVerification : EmailVerificationAction
    data object ResendVerificationEmail : EmailVerificationAction
    data object SignOut : EmailVerificationAction
}

sealed interface EmailVerificationNavigationEvent {
    data class NavigateToDashboard(val user: AuthUser) : EmailVerificationNavigationEvent
    data object NavigateToLogin : EmailVerificationNavigationEvent
}

@HiltViewModel
class EmailVerificationViewModel @Inject constructor(
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val checkEmailVerificationUseCase: CheckEmailVerificationUseCase,
    private val sendVerificationEmailUseCase: SendVerificationEmailUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EmailVerificationUiState(
            email = observeAuthStateUseCase.currentUser()?.email.orEmpty()
        )
    )
    val uiState: StateFlow<EmailVerificationUiState> = _uiState.asStateFlow()

    private val _events = Channel<EmailVerificationNavigationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            observeAuthStateUseCase().collect { user ->
                if (user != null) {
                    _uiState.update { it.copy(email = user.email) }
                }
            }
        }
    }

    fun setInitialNotice(noticeMessage: String?) {
        if (!noticeMessage.isNullOrBlank()) {
            _uiState.update { it.copy(statusMessage = noticeMessage) }
        }
    }

    fun onAction(action: EmailVerificationAction) {
        when (action) {
            EmailVerificationAction.CheckVerification -> checkVerification()
            EmailVerificationAction.ResendVerificationEmail -> resendEmail()
            EmailVerificationAction.SignOut -> signOut()
        }
    }

    private fun checkVerification() {
        val current = _uiState.value
        if (current.isCheckingVerification || current.isSigningOut) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingVerification = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            val result = checkEmailVerificationUseCase()
            result.onSuccess { user ->
                _uiState.update {
                    it.copy(
                        isCheckingVerification = false,
                        email = user.email
                    )
                }
                if (user.isEmailVerified) {
                    _events.send(EmailVerificationNavigationEvent.NavigateToDashboard(user))
                } else {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Your email is not verified yet. Please click the " +
                                "link in your inbox and try again."
                        )
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isCheckingVerification = false,
                        errorMessage = throwable.message
                            ?: "Unable to verify email status right now. Please try again."
                    )
                }
            }
        }
    }

    private fun resendEmail() {
        val current = _uiState.value
        if (
            current.isResendingEmail ||
            current.cooldownSecondsRemaining > 0 ||
            current.isSigningOut
        ) {
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResendingEmail = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            val result = sendVerificationEmailUseCase()
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isResendingEmail = false,
                        statusMessage = "Verification email sent. Please check your inbox."
                    )
                }
                startCooldown()
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isResendingEmail = false,
                        errorMessage = throwable.message
                            ?: "Could not resend verification email. Please try again."
                    )
                }
            }
        }
    }

    private fun signOut() {
        if (_uiState.value.isSigningOut) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true, errorMessage = null) }
            val result = logoutUseCase()
            result.onSuccess {
                cooldownJob?.cancel()
                _uiState.update { it.copy(isSigningOut = false) }
                _events.send(EmailVerificationNavigationEvent.NavigateToLogin)
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSigningOut = false,
                        errorMessage = throwable.message ?: "Unable to sign out right now."
                    )
                }
            }
        }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (remaining in RESEND_COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(cooldownSecondsRemaining = remaining) }
                delay(1_000L)
            }
            _uiState.update { it.copy(cooldownSecondsRemaining = 0) }
        }
    }

    companion object {
        const val RESEND_COOLDOWN_SECONDS = 60
    }
}
