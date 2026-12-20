package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Result<RegistrationOutcome> {
        AuthValidator.validateFullName(fullName)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        AuthValidator.validateEmail(email)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        AuthValidator.validateRegistrationPassword(password)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        AuthValidator.validateConfirmPassword(password, confirmPassword)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        return authRepository.register(
            fullName = fullName.trim(),
            email = email.trim(),
            password = password
        )
    }
}
