package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.TransactionRepository
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class ObserveCategoryExpensesUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(month: YearMonth): Flow<List<CategoryExpenseSummary>> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null || !user.isEmailVerified) {
                flowOf(emptyList())
            } else {
                transactionRepository.observeCategoryExpenses(user.uid, month)
            }
        }
    }
}
