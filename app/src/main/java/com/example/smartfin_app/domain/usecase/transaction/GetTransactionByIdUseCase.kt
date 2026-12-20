package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.CategoryRepository
import com.example.smartfin_app.domain.repository.TransactionRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class GetTransactionByIdUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String): Transaction? {
        val currentUser = authRepository.currentUser() ?: return null
        if (!currentUser.isEmailVerified) return null
        return transactionRepository.getTransactionById(currentUser.uid, transactionId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(transactionId: String): Flow<TransactionWithCategory?> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null || !user.isEmailVerified) {
                flowOf(null)
            } else {
                combine(
                    transactionRepository.observeTransactionById(user.uid, transactionId),
                    categoryRepository.observeCategories(null)
                ) { transaction, categories ->
                    transaction?.let { tx ->
                        val category = categories.firstOrNull { it.id == tx.categoryId }
                            ?: DefaultCategories.fallbackFor(tx.type)
                        TransactionWithCategory(tx, category)
                    }
                }
            }
        }
    }
}
