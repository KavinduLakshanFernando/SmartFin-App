package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.CategoryRepository
import com.example.smartfin_app.domain.repository.TransactionRepository
import java.time.LocalDate
import javax.inject.Inject

class UpdateTransactionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(
        transactionId: String,
        type: TransactionType,
        title: String,
        amountInput: String,
        categoryId: String,
        transactionDate: LocalDate,
        paymentMethod: String?,
        description: String?
    ): Result<Transaction> {
        val currentUser = authRepository.currentUser()
        if (currentUser == null || !currentUser.isEmailVerified) {
            return Result.failure(
                AuthFailureException(
                    message = "Please sign in with a verified account to update transactions.",
                    isRequiresReauth = true
                )
            )
        }

        val existing = transactionRepository.getTransactionById(currentUser.uid, transactionId)
            ?: return Result.failure(IllegalStateException("Transaction not found."))

        TransactionValidator.validateTitle(title)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        TransactionValidator.validateAmountInput(amountInput)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val amountMinor = CurrencyUtils.parseLkrToMinor(amountInput)
            ?: return Result.failure(IllegalArgumentException("Enter a valid LKR amount greater than 0."))

        TransactionValidator.validateDate(transactionDate)?.let {
            return Result.failure(IllegalArgumentException(it))
        }

        val trimmedDescription = description?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedDescription != null) {
            TransactionValidator.validateDescription(trimmedDescription)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
        }

        val trimmedPaymentMethod = paymentMethod?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedPaymentMethod != null) {
            TransactionValidator.validatePaymentMethod(trimmedPaymentMethod)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
        }

        val category = categoryRepository.getCategoryById(categoryId)
        TransactionValidator.validateCategory(category, type)?.let {
            return Result.failure(IllegalArgumentException(it))
        }

        val updated = existing.copy(
            type = type,
            amountMinor = amountMinor,
            categoryId = categoryId,
            title = title.trim(),
            description = trimmedDescription,
            paymentMethod = trimmedPaymentMethod,
            transactionDate = transactionDate,
            updatedAt = System.currentTimeMillis()
        )

        return transactionRepository.updateTransaction(updated).map { updated }
    }
}
