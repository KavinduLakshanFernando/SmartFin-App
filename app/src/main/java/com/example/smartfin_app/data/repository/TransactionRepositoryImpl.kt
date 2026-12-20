package com.example.smartfin_app.data.repository

import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.data.mapper.TransactionMapper
import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.TransactionRepository
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao
) : TransactionRepository {

    override fun observeTransactions(
        userId: String,
        filter: TransactionFilter
    ): Flow<List<Transaction>> {
        val escapedSearch = escapeLikeQuery(filter.searchQuery.trim())
        return transactionDao.observeFilteredForUser(
            userId = userId,
            type = filter.type,
            categoryId = filter.categoryId,
            startDate = filter.startDate,
            endDate = filter.endDate,
            escapedSearchQuery = escapedSearch
        ).map { entities ->
            entities.map(TransactionMapper::toDomain)
        }
    }

    override fun observeTransactionById(
        userId: String,
        transactionId: String
    ): Flow<Transaction?> {
        return transactionDao.observeByIdForUser(userId = userId, id = transactionId)
            .map { entity -> entity?.let(TransactionMapper::toDomain) }
    }

    override suspend fun getTransactionById(
        userId: String,
        transactionId: String
    ): Transaction? {
        return transactionDao.getByIdForUser(userId = userId, id = transactionId)
            ?.let(TransactionMapper::toDomain)
    }

    override fun observeRecentTransactions(
        userId: String,
        limit: Int
    ): Flow<List<Transaction>> {
        return transactionDao.observeRecentForUser(userId = userId, limit = limit)
            .map { entities -> entities.map(TransactionMapper::toDomain) }
    }

    override fun observeFinancialSummary(
        userId: String,
        month: YearMonth
    ): Flow<FinancialSummary> {
        val startDate = month.atDay(1)
        val endDate = month.atEndOfMonth()

        return combine(
            transactionDao.observeTotalByTypeThroughDate(userId, TransactionType.INCOME, endDate),
            transactionDao.observeTotalByTypeThroughDate(userId, TransactionType.EXPENSE, endDate),
            transactionDao.observeTotalByTypeInRange(userId, TransactionType.INCOME, startDate, endDate),
            transactionDao.observeTotalByTypeInRange(userId, TransactionType.EXPENSE, startDate, endDate)
        ) { totalIncome, totalExpense, monthlyIncome, monthlyExpense ->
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
        val startDate = month.atDay(1)
        val endDate = month.atEndOfMonth()

        return combine(
            transactionDao.observeCategoryTotalsInRange(
                userId = userId,
                type = TransactionType.EXPENSE,
                startDate = startDate,
                endDate = endDate
            ),
            categoryDao.observeByType(TransactionType.EXPENSE).onStart {
                categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))
            }
        ) { tuples, categoryEntities ->
            val categoriesById = categoryEntities.associateBy({ it.id }, CategoryMapper::toDomain)
            val fallback = DefaultCategories.fallbackFor(TransactionType.EXPENSE)
            tuples.map { tuple ->
                CategoryExpenseSummary(
                    category = categoriesById[tuple.categoryId] ?: fallback,
                    totalMinor = tuple.totalMinor,
                    transactionCount = tuple.transactionCount
                )
            }
        }
    }

    override suspend fun addTransaction(transaction: Transaction): Result<Unit> {
        return try {
            categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))
            transactionDao.insert(TransactionMapper.toEntity(transaction))
            Result.success(Unit)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException("Unable to save transaction locally.", t))
        }
    }

    override suspend fun updateTransaction(transaction: Transaction): Result<Unit> {
        return try {
            val updatedRows = transactionDao.updateForUser(
                id = transaction.id,
                userId = transaction.userId,
                type = transaction.type,
                amountMinor = transaction.amountMinor,
                categoryId = transaction.categoryId,
                title = transaction.title,
                description = transaction.description,
                paymentMethod = transaction.paymentMethod,
                transactionDate = transaction.transactionDate,
                updatedAt = transaction.updatedAt
            )
            if (updatedRows > 0) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Transaction not found for the current user."))
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException("Unable to update transaction locally.", t))
        }
    }

    override suspend fun deleteTransaction(
        userId: String,
        transactionId: String
    ): Result<Unit> {
        return try {
            val deletedRows = transactionDao.deleteForUser(userId = userId, id = transactionId)
            if (deletedRows > 0) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Transaction not found for the current user."))
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException("Unable to delete transaction locally.", t))
        }
    }

    private fun escapeLikeQuery(raw: String): String {
        if (raw.isEmpty()) return ""
        return raw
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }
}
