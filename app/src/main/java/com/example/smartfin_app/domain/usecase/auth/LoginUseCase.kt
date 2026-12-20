package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.core.utils.AuthValidator
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<AuthUser> {
        AuthValidator.validateEmail(email)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        AuthValidator.validateLoginPassword(password)?.let { error ->
            return Result.failure(AuthFailureException(error))
        }
        return authRepository.login(email.trim(), password)
    }
}
