package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.TransactionRepository
import java.time.YearMonth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTransactionRepository : TransactionRepository {

    private val transactionsState = MutableStateFlow<List<Transaction>>(emptyList())

    var pendingGate: CompletableDeferred<Unit>? = null
    var nextAddResult: Result<Unit>? = null
    var nextUpdateResult: Result<Unit>? = null
    var nextDeleteResult: Result<Unit>? = null

    var addCallCount = 0
        private set
    var updateCallCount = 0
        private set
    var deleteCallCount = 0
        private set

    fun seed(vararg items: Transaction) {
        transactionsState.value = items.toList()
    }

    fun snapshot(): List<Transaction> = transactionsState.value

    override fun observeTransactions(
        userId: String,
        filter: TransactionFilter
    ): Flow<List<Transaction>> {
        val query = filter.searchQuery.trim().lowercase()
        return transactionsState.map { all ->
            all.asSequence()
                .filter { it.userId == userId }
                .filter { filter.type == null || it.type == filter.type }
                .filter { filter.categoryId == null || it.categoryId == filter.categoryId }
                .filter { filter.startDate == null || !it.transactionDate.isBefore(filter.startDate) }
                .filter { filter.endDate == null || !it.transactionDate.isAfter(filter.endDate) }
                .filter {
                    query.isEmpty() ||
                        it.title.lowercase().contains(query) ||
                        (it.description?.lowercase()?.contains(query) == true)
                }
                .sortedWith(
                    compareByDescending<Transaction> { it.transactionDate }
                        .thenByDescending { it.createdAt }
                )
                .toList()
        }
    }

    override fun observeTransactionById(userId: String, transactionId: String): Flow<Transaction?> {
        return transactionsState.map { all ->
            all.find { it.userId == userId && it.id == transactionId }
        }
    }

    override suspend fun getTransactionById(userId: String, transactionId: String): Transaction? {
        return transactionsState.value.find { it.userId == userId && it.id == transactionId }
    }

    override fun observeRecentTransactions(userId: String, limit: Int): Flow<List<Transaction>> {
        return transactionsState.map { all ->
            all.filter { it.userId == userId }
                .sortedWith(
                    compareByDescending<Transaction> { it.transactionDate }
                        .thenByDescending { it.createdAt }
                )
                .take(limit)
        }
    }

    override fun observeFinancialSummary(userId: String, month: YearMonth): Flow<FinancialSummary> {
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        return transactionsState.map { all ->
            val throughEnd = all.filter {
                it.userId == userId && !it.transactionDate.isAfter(monthEnd)
            }
            val inMonth = throughEnd.filter { !it.transactionDate.isBefore(monthStart) }

            val totalIncome = throughEnd.filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountMinor }
            val totalExpense = throughEnd.filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountMinor }
            val monthlyIncome = inMonth.filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountMinor }
            val monthlyExpense = inMonth.filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountMinor }

            FinancialSummary(
                totalBalanceMinor = totalIncome - totalExpense,
                totalIncomeMinor = totalIncome,
                totalExpenseMinor = totalExpense,
                monthlyIncomeMinor = monthlyIncome,
                monthlyExpenseMinor = monthlyExpense
            )
        }
    }

    override fun observeCategoryExpenses(
        userId: String,
        month: YearMonth
    ): Flow<List<CategoryExpenseSummary>> {
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        return transactionsState.map { all ->
            all.filter {
                it.userId == userId &&
                    it.type == TransactionType.EXPENSE &&
                    !it.transactionDate.isBefore(monthStart) &&
                    !it.transactionDate.isAfter(monthEnd)
            }.groupBy { it.categoryId }
                .map { (categoryId, items) ->
                    CategoryExpenseSummary(
                        category = DefaultCategories.findById(categoryId)
                            ?: DefaultCategories.fallbackFor(TransactionType.EXPENSE),
                        totalMinor = items.sumOf { it.amountMinor },
                        transactionCount = items.size
                    )
                }
                .sortedByDescending { it.totalMinor }
        }
    }

    override suspend fun addTransaction(transaction: Transaction): Result<Unit> {
        addCallCount++
        pendingGate?.await()
        nextAddResult?.let { return it }
        transactionsState.value = transactionsState.value + transaction
        return Result.success(Unit)
    }

    override suspend fun updateTransaction(transaction: Transaction): Result<Unit> {
        updateCallCount++
        pendingGate?.await()
        nextUpdateResult?.let { return it }
        val existing = transactionsState.value.find {
            it.id == transaction.id && it.userId == transaction.userId
        } ?: return Result.failure(IllegalStateException("Transaction not found."))

        transactionsState.value = transactionsState.value.map {
            if (it.id == existing.id && it.userId == existing.userId) transaction else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        deleteCallCount++
        pendingGate?.await()
        nextDeleteResult?.let { return it }
        val removed = transactionsState.value.any { it.id == transactionId && it.userId == userId }
        if (!removed) {
            return Result.failure(IllegalStateException("Transaction not found."))
        }
        transactionsState.value = transactionsState.value.filterNot {
            it.id == transactionId && it.userId == userId
        }
        return Result.success(Unit)
    }
}
