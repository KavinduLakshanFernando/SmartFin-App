package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionFilter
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

class ObserveTransactionsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(filter: TransactionFilter = TransactionFilter()): Flow<List<TransactionWithCategory>> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null || !user.isEmailVerified) {
                flowOf(emptyList())
            } else {
                combine(
                    transactionRepository.observeTransactions(user.uid, filter),
                    categoryRepository.observeCategories(null)
                ) { transactions, categories ->
                    val categoriesById = categories.associateBy { it.id }
                    transactions.map { tx ->
                        TransactionWithCategory(
                            transaction = tx,
                            category = categoriesById[tx.categoryId]
                                ?: DefaultCategories.fallbackFor(tx.type)
                        )
                    }
                }
            }
        }
    }
}
