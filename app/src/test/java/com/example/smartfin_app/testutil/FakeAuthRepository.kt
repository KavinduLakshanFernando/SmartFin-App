package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Test-only fake [AuthRepository] for JVM unit tests.
 */
class FakeAuthRepository : AuthRepository {

    private val authState = MutableStateFlow<AuthUser?>(null)

    var nextLoginResult: Result<AuthUser>? = null
    var nextRegisterResult: Result<RegistrationOutcome>? = null
    var nextPasswordResetResult: Result<Unit> = Result.success(Unit)
    var nextSendVerificationResult: Result<Unit> = Result.success(Unit)
    var nextReloadResult: Result<AuthUser>? = null
    var nextLogoutResult: Result<Unit> = Result.success(Unit)

    var pendingGate: CompletableDeferred<Unit>? = null

    var loginCallCount = 0
        private set
    var registerCallCount = 0
        private set
    var resetCallCount = 0
        private set
    var sendVerificationCallCount = 0
        private set
    var reloadCallCount = 0
        private set
    var logoutCallCount = 0
        private set

    fun setCurrentUser(user: AuthUser?) {
        authState.value = user
    }

    override fun observeAuthState(): Flow<AuthUser?> = authState.asStateFlow()

    override fun currentUser(): AuthUser? = authState.value

    override suspend fun login(email: String, password: String): Result<AuthUser> {
        loginCallCount++
        pendingGate?.await()
        val result = nextLoginResult ?: Result.success(
            AuthUser(
                uid = "uid-1",
                email = email,
                displayName = "SmartFin User",
                isEmailVerified = true
            )
        )
        result.onSuccess { authState.value = it }
        return result
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<RegistrationOutcome> {
        registerCallCount++
        pendingGate?.await()
        val result = nextRegisterResult ?: Result.success(
            RegistrationOutcome(
                user = AuthUser(
                    uid = "uid-reg",
                    email = email,
                    displayName = fullName,
                    isEmailVerified = false
                ),
                verificationEmailSent = true
            )
        )
        result.onSuccess { authState.value = it.user }
        return result
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        resetCallCount++
        pendingGate?.await()
        return nextPasswordResetResult
    }

    override suspend fun sendVerificationEmail(): Result<Unit> {
        sendVerificationCallCount++
        pendingGate?.await()
        return nextSendVerificationResult
    }

    override suspend fun reloadAndCheckEmailVerification(): Result<AuthUser> {
        reloadCallCount++
        pendingGate?.await()
        val result = nextReloadResult ?: authState.value?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("No signed-in user"))
        result.onSuccess { authState.value = it }
        return result
    }

    override suspend fun logout(): Result<Unit> {
        logoutCallCount++
        val result = nextLogoutResult
        result.onSuccess { authState.value = null }
        return result
    }
}
