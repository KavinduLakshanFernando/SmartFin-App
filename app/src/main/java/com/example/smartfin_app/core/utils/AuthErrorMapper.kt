package com.example.smartfin_app.core.utils

import com.example.smartfin_app.domain.model.AuthFailureException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import java.io.IOException

/**
 * Maps Firebase Authentication and network exceptions to user-friendly [AuthFailureException]s
 * without leaking sensitive details or internal error codes.
 */
object AuthErrorMapper {

    const val FIREBASE_NOT_CONFIGURED_MESSAGE =
        "Firebase Authentication is not configured. Add google-services.json for smartfin-7a736."

    fun map(throwable: Throwable): AuthFailureException {
        if (throwable is AuthFailureException) return throwable

        return when (throwable) {
            is FirebaseNetworkException, is IOException -> AuthFailureException(
                message = "Unable to connect right now. Please check your internet connection and try again.",
                isNetworkError = true,
                cause = throwable
            )

            is FirebaseTooManyRequestsException -> AuthFailureException(
                message = "Too many attempts. Please wait a moment before trying again.",
                cause = throwable
            )

            is FirebaseAuthWeakPasswordException -> AuthFailureException(
                message = "Password is too weak. Use at least ${AuthValidator.MIN_PASSWORD_LENGTH} characters.",
                cause = throwable
            )

            is FirebaseAuthUserCollisionException -> AuthFailureException(
                message = "An account with this email address already exists. Please sign in instead.",
                cause = throwable
            )

            is FirebaseAuthRecentLoginRequiredException -> AuthFailureException(
                message = "For your security, please sign in again to continue.",
                isRequiresReauth = true,
                cause = throwable
            )

            is FirebaseAuthInvalidUserException -> mapErrorCode(
                errorCode = throwable.errorCode,
                throwable = throwable
            )

            is FirebaseAuthInvalidCredentialsException -> mapErrorCode(
                errorCode = throwable.errorCode,
                throwable = throwable
            )

            is FirebaseAuthException -> mapErrorCode(
                errorCode = throwable.errorCode,
                throwable = throwable
            )

            is IllegalStateException -> {
                val isConfigMissing = throwable.message
                    ?.contains("FirebaseApp", ignoreCase = true) == true
                AuthFailureException(
                    message = if (isConfigMissing) {
                        FIREBASE_NOT_CONFIGURED_MESSAGE
                    } else {
                        "Authentication could not be completed. Please try again."
                    },
                    isConfigurationMissing = isConfigMissing,
                    cause = throwable
                )
            }

            else -> AuthFailureException(
                message = "Something went wrong during authentication. Please try again.",
                cause = throwable
            )
        }
    }

    fun mapErrorCode(
        errorCode: String,
        throwable: Throwable? = null
    ): AuthFailureException {
        return when (errorCode) {
            "ERROR_INVALID_EMAIL" -> AuthFailureException(
                message = "Please enter a valid email address.",
                cause = throwable
            )

            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_USER_NOT_FOUND" -> AuthFailureException(
                message = "Invalid email or password. Please check your credentials and try again.",
                cause = throwable
            )

            "ERROR_USER_DISABLED" -> AuthFailureException(
                message = "This account has been disabled. Please contact support.",
                cause = throwable
            )

            "ERROR_EMAIL_ALREADY_IN_USE" -> AuthFailureException(
                message = "An account with this email address already exists. Please sign in instead.",
                cause = throwable
            )

            "ERROR_WEAK_PASSWORD" -> AuthFailureException(
                message = "Password is too weak. Use at least ${AuthValidator.MIN_PASSWORD_LENGTH} characters.",
                cause = throwable
            )

            "ERROR_TOO_MANY_REQUESTS" -> AuthFailureException(
                message = "Too many attempts. Please wait a moment before trying again.",
                cause = throwable
            )

            "ERROR_NETWORK_REQUEST_FAILED" -> AuthFailureException(
                message = "Unable to connect right now. Please check your internet connection and try again.",
                isNetworkError = true,
                cause = throwable
            )

            "ERROR_USER_TOKEN_EXPIRED",
            "ERROR_INVALID_USER_TOKEN" -> AuthFailureException(
                message = "Your session has expired. Please sign in again.",
                isRequiresReauth = true,
                cause = throwable
            )

            else -> AuthFailureException(
                message = "Authentication failed. Please try again.",
                cause = throwable
            )
        }
    }
}
