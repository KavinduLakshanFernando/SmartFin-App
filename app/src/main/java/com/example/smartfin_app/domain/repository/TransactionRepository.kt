package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeTransactions(userId: String, filter: TransactionFilter): Flow<List<Transaction>>
    fun observeTransactionById(userId: String, transactionId: String): Flow<Transaction?>
    suspend fun getTransactionById(userId: String, transactionId: String): Transaction?
    fun observeRecentTransactions(userId: String, limit: Int): Flow<List<Transaction>>
    fun observeFinancialSummary(userId: String, month: YearMonth): Flow<FinancialSummary>
    fun observeCategoryExpenses(userId: String, month: YearMonth): Flow<List<CategoryExpenseSummary>>
    suspend fun addTransaction(transaction: Transaction): Result<Unit>
    suspend fun updateTransaction(transaction: Transaction): Result<Unit>
    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit>
}
