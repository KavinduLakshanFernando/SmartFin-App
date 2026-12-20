package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.RegistrationOutcome
import kotlinx.coroutines.flow.Flow

/**
 * Authentication contract implemented by the data layer and consumed by domain use cases.
 */
interface AuthRepository {
    fun observeAuthState(): Flow<AuthUser?>
    fun currentUser(): AuthUser?
    suspend fun login(email: String, password: String): Result<AuthUser>
    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<RegistrationOutcome>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun sendVerificationEmail(): Result<Unit>
    suspend fun reloadAndCheckEmailVerification(): Result<AuthUser>
    suspend fun logout(): Result<Unit>
}
