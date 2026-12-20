package com.example.smartfin_app.domain.model

/**
 * Pure domain representation of an authenticated SmartFin user.
 */
data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val isEmailVerified: Boolean
)

/**
 * Outcome of user registration, capturing partial failures (for example, account created
 * while sending the initial verification email failed) without creating duplicate accounts.
 */
data class RegistrationOutcome(
    val user: AuthUser,
    val verificationEmailSent: Boolean,
    val noticeMessage: String? = null
)

/**
 * Domain-level authentication exception free of Firebase SDK types.
 */
class AuthFailureException(
    override val message: String,
    val isNetworkError: Boolean = false,
    val isRequiresReauth: Boolean = false,
    val isConfigurationMissing: Boolean = false,
    cause: Throwable? = null
) : Exception(message, cause)
