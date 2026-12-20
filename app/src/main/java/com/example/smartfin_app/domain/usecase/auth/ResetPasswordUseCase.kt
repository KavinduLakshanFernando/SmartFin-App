package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject

class ResetPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String): Result<Unit> {
        AuthValidator.validateEmail(email)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        return authRepository.sendPasswordResetEmail(email.trim())
    }
}
