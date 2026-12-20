package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject

class SendVerificationEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> = authRepository.sendVerificationEmail()
}
