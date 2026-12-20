package com.example.smartfin_app.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.repository.OnboardingRepository
import com.example.smartfin_app.domain.usecase.auth.CheckEmailVerificationUseCase
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Application-wide authentication session states.
 */
sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class AuthenticatedUnverified(val user: AuthUser) : AuthSessionState
    data class AuthenticatedVerified(val user: AuthUser) : AuthSessionState
    data class RecoverableError(
        val message: String,
        val lastKnownUser: AuthUser? = null
    ) : AuthSessionState
}

@HiltViewModel
class AuthSessionViewModel @Inject constructor(
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val checkEmailVerificationUseCase: CheckEmailVerificationUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val onboardingRepository: OnboardingRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Loading)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    val onboardingCompleted: StateFlow<Boolean?> = onboardingRepository.isOnboardingCompleted()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    @Volatile
    private var initialRestoreCompleted = false

    init {
        viewModelScope.launch {
            restoreSessionInternal()
            initialRestoreCompleted = true
            observeAuthChanges()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted()
        }
    }

    fun retrySessionRestore() {
        viewModelScope.launch {
            _sessionState.value = AuthSessionState.Loading
            restoreSessionInternal()
            if (!initialRestoreCompleted) {
                initialRestoreCompleted = true
                observeAuthChanges()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val result = logoutUseCase()
            result.onSuccess {
                _sessionState.value = AuthSessionState.Unauthenticated
            }.onFailure { error ->
                val lastKnown = when (val current = _sessionState.value) {
                    is AuthSessionState.AuthenticatedVerified -> current.user
                    is AuthSessionState.AuthenticatedUnverified -> current.user
                    is AuthSessionState.RecoverableError -> current.lastKnownUser
                    else -> null
                }
                if (lastKnown == null) {
                    _sessionState.value = AuthSessionState.Unauthenticated
                } else {
                    _sessionState.value = AuthSessionState.RecoverableError(
                        message = error.message ?: "Unable to sign out right now.",
                        lastKnownUser = lastKnown
                    )
                }
            }
        }
    }

    private suspend fun restoreSessionInternal() {
        val cachedUser = observeAuthStateUseCase.currentUser()
        if (cachedUser == null) {
            _sessionState.value = AuthSessionState.Unauthenticated
            return
        }

        val reloadResult = checkEmailVerificationUseCase()
        reloadResult.onSuccess { refreshedUser ->
            _sessionState.value = if (refreshedUser.isEmailVerified) {
                AuthSessionState.AuthenticatedVerified(refreshedUser)
            } else {
                AuthSessionState.AuthenticatedUnverified(refreshedUser)
            }
        }.onFailure { throwable ->
            val authFailure = throwable as? AuthFailureException
            when {
                authFailure?.isRequiresReauth == true -> {
                    _sessionState.value = AuthSessionState.Unauthenticated
                }
                else -> {
                    // Preserve cached session context instead of treating temporary network
                    // failures as an involuntary logout.
                    _sessionState.value = AuthSessionState.RecoverableError(
                        message = throwable.message
                            ?: "Unable to verify your session right now. Please try again.",
                        lastKnownUser = cachedUser
                    )
                }
            }
        }
    }

    private suspend fun observeAuthChanges() {
        observeAuthStateUseCase()
            .dropWhile { !initialRestoreCompleted }
            .collect { user ->
                val current = _sessionState.value
                _sessionState.value = when {
                    user == null -> AuthSessionState.Unauthenticated
                    current is AuthSessionState.RecoverableError &&
                        current.lastKnownUser?.uid == user.uid &&
                        current.lastKnownUser.isEmailVerified == user.isEmailVerified -> current
                    user.isEmailVerified -> AuthSessionState.AuthenticatedVerified(user)
                    else -> AuthSessionState.AuthenticatedUnverified(user)
                }
            }
    }
}
