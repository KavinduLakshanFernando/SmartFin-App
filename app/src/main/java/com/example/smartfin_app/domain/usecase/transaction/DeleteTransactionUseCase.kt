package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.TransactionRepository
import javax.inject.Inject

class DeleteTransactionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String): Result<Unit> {
        val currentUser = authRepository.currentUser()
        if (currentUser == null || !currentUser.isEmailVerified) {
            return Result.failure(
                AuthFailureException(
                    message = "Please sign in with a verified account to delete transactions.",
                    isRequiresReauth = true
                )
            )
        }
        return transactionRepository.deleteTransaction(
            userId = currentUser.uid,
            transactionId = transactionId
        )
    }
}
