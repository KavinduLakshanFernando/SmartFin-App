package com.example.smartfin_app.core.utils

/**
 * Pure Kotlin validation rules for authentication forms.
 */
object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 8
    const val MIN_FULL_NAME_LENGTH = 2

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$"
    )

    fun validateFullName(fullName: String): String? {
        val trimmed = fullName.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required."
            trimmed.length < MIN_FULL_NAME_LENGTH ->
                "Full name must be at least $MIN_FULL_NAME_LENGTH characters."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email address is required."
            !EMAIL_REGEX.matches(trimmed) -> "Enter a valid email address."
            else -> null
        }
    }

    fun validateLoginPassword(password: String): String? {
        return if (password.isBlank()) {
            "Password is required."
        } else {
            null
        }
    }

    fun validateRegistrationPassword(password: String): String? {
        return when {
            password.isEmpty() -> "Password is required."
            password.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least $MIN_PASSWORD_LENGTH characters."
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            password != confirmPassword -> "Passwords do not match."
            else -> null
        }
    }
}
