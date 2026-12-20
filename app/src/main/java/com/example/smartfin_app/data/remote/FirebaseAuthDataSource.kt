package com.example.smartfin_app.data.remote

import com.example.smartfin_app.core.utils.AuthErrorMapper
import com.example.smartfin_app.data.mapper.AuthUserMapper
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.userProfileChangeRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

/**
 * Data source wrapping [FirebaseAuth] SDK operations.
 * Accepts a nullable [FirebaseAuth] instance so the app fails safely with a clear
 * configuration message when google-services.json has not yet been provided.
 */
@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth?
) {
    /**
     * Incremented after explicit reload/profile updates because Firebase's AuthStateListener
     * does not always fire on user.reload() or updateProfile() changes.
     */
    private val userRefreshSignal = MutableStateFlow(0L)

    fun observeAuthState(): Flow<AuthUser?> {
        val auth = firebaseAuth ?: return callbackFlow {
            trySend(null)
            awaitClose {}
        }

        val listenerFlow = callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { instance ->
                trySend(instance.currentUser?.let(AuthUserMapper::toDomain))
            }
            auth.addAuthStateListener(listener)
            trySend(auth.currentUser?.let(AuthUserMapper::toDomain))
            awaitClose {
                auth.removeAuthStateListener(listener)
            }
        }

        return combine(listenerFlow, userRefreshSignal) { _, _ ->
            auth.currentUser?.let(AuthUserMapper::toDomain)
        }
    }

    fun currentUser(): AuthUser? {
        return firebaseAuth?.currentUser?.let(AuthUserMapper::toDomain)
    }

    suspend fun login(email: String, password: String): Result<AuthUser> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: return Result.failure(
                AuthFailureException("Unable to load your account. Please try again.")
            )
            try {
                user.reload().await()
                if (user.isEmailVerified) {
                    user.getIdToken(true).await()
                }
            } catch (reloadError: Throwable) {
                if (reloadError is CancellationException) throw reloadError
                // Keep authenticated user if reload fails transiently; verification check
                // still uses the latest available state without creating a phantom logout.
            }
            val domainUser = AuthUserMapper.toDomain(auth.currentUser ?: user)
            notifyUserRefreshed()
            Result.success(domainUser)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(AuthErrorMapper.map(t))
        }
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<RegistrationOutcome> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: return Result.failure(
                AuthFailureException("Account creation failed. Please try again.")
            )

            var profileUpdated = true
            try {
                val profileRequest = userProfileChangeRequest {
                    displayName = fullName
                }
                firebaseUser.updateProfile(profileRequest).await()
            } catch (profileError: Throwable) {
                if (profileError is CancellationException) throw profileError
                profileUpdated = false
            }

            var verificationEmailSent = true
            try {
                firebaseUser.sendEmailVerification().await()
            } catch (emailError: Throwable) {
                if (emailError is CancellationException) throw emailError
                verificationEmailSent = false
            }

            val mapped = AuthUserMapper.toDomain(auth.currentUser ?: firebaseUser).let { user ->
                if (user.displayName.isBlank() && fullName.isNotBlank()) {
                    user.copy(displayName = fullName)
                } else {
                    user
                }
            }
            notifyUserRefreshed()

            val notice = when {
                !verificationEmailSent ->
                    "Account created, but we couldn't send the verification email yet. Tap Resend below."
                !profileUpdated ->
                    "Account created and verification email sent."
                else -> null
            }

            Result.success(
                RegistrationOutcome(
                    user = mapped,
                    verificationEmailSent = verificationEmailSent,
                    noticeMessage = notice
                )
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(AuthErrorMapper.map(t))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            // Avoid account enumeration when Firebase reports user-not-found.
            if (t is FirebaseAuthInvalidUserException && t.errorCode == "ERROR_USER_NOT_FOUND") {
                Result.success(Unit)
            } else {
                Result.failure(AuthErrorMapper.map(t))
            }
        }
    }

    suspend fun sendVerificationEmail(): Result<Unit> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        val user = auth.currentUser ?: return Result.failure(
            AuthFailureException(
                message = "No active account found. Please sign in again.",
                isRequiresReauth = true
            )
        )
        return try {
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(AuthErrorMapper.map(t))
        }
    }

    suspend fun reloadAndCheckEmailVerification(): Result<AuthUser> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        val user = auth.currentUser ?: return Result.failure(
            AuthFailureException(
                message = "Your session has ended. Please sign in again.",
                isRequiresReauth = true
            )
        )
        return try {
            user.reload().await()
            val refreshedUser = auth.currentUser ?: return Result.failure(
                AuthFailureException(
                    message = "Your session is no longer active. Please sign in again.",
                    isRequiresReauth = true
                )
            )
            if (refreshedUser.isEmailVerified) {
                refreshedUser.getIdToken(true).await()
            }
            val domainUser = AuthUserMapper.toDomain(refreshedUser)
            notifyUserRefreshed()
            Result.success(domainUser)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(AuthErrorMapper.map(t))
        }
    }

    fun logout(): Result<Unit> {
        val auth = requireAuth().getOrElse { return Result.failure(it) }
        auth.signOut()
        notifyUserRefreshed()
        return Result.success(Unit)
    }

    private fun requireAuth(): Result<FirebaseAuth> {
        val auth = firebaseAuth
        return if (auth != null) {
            Result.success(auth)
        } else {
            Result.failure(
                AuthFailureException(
                    message = AuthErrorMapper.FIREBASE_NOT_CONFIGURED_MESSAGE,
                    isConfigurationMissing = true
                )
            )
        }
    }

    private fun notifyUserRefreshed() {
        userRefreshSignal.value = userRefreshSignal.value + 1
    }
}
