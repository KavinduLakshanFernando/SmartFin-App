package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject

class CheckEmailVerificationUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<AuthUser> =
        authRepository.reloadAndCheckEmailVerification()
}
