package com.example.smartfin_app.data.repository

import com.example.smartfin_app.data.remote.FirebaseAuthDataSource
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.RegistrationOutcome
import com.example.smartfin_app.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuthDataSource: FirebaseAuthDataSource
) : AuthRepository {

    override fun observeAuthState(): Flow<AuthUser?> =
        firebaseAuthDataSource.observeAuthState()

    override fun currentUser(): AuthUser? =
        firebaseAuthDataSource.currentUser()

    override suspend fun login(email: String, password: String): Result<AuthUser> =
        firebaseAuthDataSource.login(email = email, password = password)

    override suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<RegistrationOutcome> =
        firebaseAuthDataSource.register(
            fullName = fullName,
            email = email,
            password = password
        )

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> =
        firebaseAuthDataSource.sendPasswordResetEmail(email = email)

    override suspend fun sendVerificationEmail(): Result<Unit> =
        firebaseAuthDataSource.sendVerificationEmail()

    override suspend fun reloadAndCheckEmailVerification(): Result<AuthUser> =
        firebaseAuthDataSource.reloadAndCheckEmailVerification()

    override suspend fun logout(): Result<Unit> =
        firebaseAuthDataSource.logout()
}
