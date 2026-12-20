package com.example.smartfin_app.domain.usecase.auth

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAuthStateUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<AuthUser?> = authRepository.observeAuthState()

    fun currentUser(): AuthUser? = authRepository.currentUser()
}
