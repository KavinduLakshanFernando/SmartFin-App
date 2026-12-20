package com.example.smartfin_app.data.repository

import androidx.room.withTransaction
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.ReceiptAttachmentDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.entity.OutboxEntity
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.data.mapper.OutboxPayloadSerializer
import com.example.smartfin_app.data.mapper.TransactionMapper
import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.SyncScheduler
import com.example.smartfin_app.domain.repository.TransactionRepository
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val database: SmartFinDatabase,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val outboxDao: OutboxDao,
    private val receiptAttachmentDao: ReceiptAttachmentDao,
    private val receiptFileDataSource: ReceiptFileDataSource,
    private val syncScheduler: SyncScheduler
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
            database.withTransaction {
                categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))
                val pendingEntity = TransactionMapper.toEntity(transaction).copy(
                    syncStatus = SyncStatus.PENDING,
                    remoteRevision = 0L,
                    localVersion = 1L,
                    isDeleted = false,
                    deletedAt = null,
                    lastSyncedAt = null
                )
                transactionDao.insert(pendingEntity)
                outboxDao.upsert(
                    OutboxEntity(
                        operationId = UUID.randomUUID().toString(),
                        userId = pendingEntity.userId,
                        transactionId = pendingEntity.id,
                        operationType = OutboxOperationType.UPSERT,
                        localVersion = pendingEntity.localVersion,
                        baseRemoteRevision = pendingEntity.remoteRevision,
                        payload = OutboxPayloadSerializer.encodeEntity(pendingEntity),
                        createdAt = pendingEntity.createdAt
                    )
                )
            }
            syncScheduler.scheduleUserSync(transaction.userId)
            Result.success(Unit)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException("Unable to save transaction locally.", t))
        }
    }

    override suspend fun updateTransaction(transaction: Transaction): Result<Unit> {
        return try {
            val updated = database.withTransaction {
                val existing = transactionDao.getByIdIncludingDeletedForUser(
                    userId = transaction.userId,
                    id = transaction.id
                ) ?: return@withTransaction false
                if (existing.isDeleted) return@withTransaction false

                val nextLocalVersion = existing.localVersion + 1L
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
                    updatedAt = transaction.updatedAt,
                    localVersion = nextLocalVersion,
                    syncStatus = SyncStatus.PENDING
                )
                if (updatedRows == 0) return@withTransaction false

                // Collapse unstarted pending ops for this transaction while keeping any in-flight op intact.
                outboxDao.deleteIdleForTransaction(transaction.userId, transaction.id)
                val updatedEntity = existing.copy(
                    type = transaction.type,
                    amountMinor = transaction.amountMinor,
                    categoryId = transaction.categoryId,
                    title = transaction.title,
                    description = transaction.description,
                    paymentMethod = transaction.paymentMethod,
                    transactionDate = transaction.transactionDate,
                    updatedAt = transaction.updatedAt,
                    localVersion = nextLocalVersion,
                    syncStatus = SyncStatus.PENDING
                )
                outboxDao.upsert(
                    OutboxEntity(
                        operationId = UUID.randomUUID().toString(),
                        userId = transaction.userId,
                        transactionId = transaction.id,
                        operationType = OutboxOperationType.UPSERT,
                        localVersion = nextLocalVersion,
                        baseRemoteRevision = existing.remoteRevision,
                        payload = OutboxPayloadSerializer.encodeEntity(updatedEntity),
                        createdAt = transaction.updatedAt
                    )
                )
                true
            }
            if (updated) {
                syncScheduler.scheduleUserSync(transaction.userId)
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
            val filesToDelete = mutableListOf<String>()
            val deleted = database.withTransaction {
                val existing = transactionDao.getByIdIncludingDeletedForUser(
                    userId = userId,
                    id = transactionId
                ) ?: return@withTransaction false
                if (existing.isDeleted) return@withTransaction false

                val deletedAt = System.currentTimeMillis()
                val nextLocalVersion = existing.localVersion + 1L
                val affectedRows = transactionDao.softDeleteForUser(
                    userId = userId,
                    id = transactionId,
                    deletedAt = deletedAt,
                    localVersion = nextLocalVersion,
                    syncStatus = SyncStatus.PENDING
                )
                if (affectedRows == 0) return@withTransaction false

                outboxDao.deleteIdleForTransaction(userId, transactionId)
                val attachments = receiptAttachmentDao.getAllByTransactionId(userId, transactionId)
                attachments.forEach { filesToDelete += it.relativeFilePath }
                if (attachments.isNotEmpty()) {
                    receiptAttachmentDao.deleteByTransactionId(userId, transactionId)
                }

                val tombstoned = existing.copy(
                    isDeleted = true,
                    deletedAt = deletedAt,
                    updatedAt = deletedAt,
                    localVersion = nextLocalVersion,
                    syncStatus = SyncStatus.PENDING
                )
                outboxDao.upsert(
                    OutboxEntity(
                        operationId = UUID.randomUUID().toString(),
                        userId = userId,
                        transactionId = transactionId,
                        operationType = OutboxOperationType.DELETE,
                        localVersion = nextLocalVersion,
                        baseRemoteRevision = existing.remoteRevision,
                        payload = OutboxPayloadSerializer.encodeEntity(tombstoned),
                        createdAt = deletedAt
                    )
                )
                true
            }
            if (deleted) {
                filesToDelete.forEach { relPath ->
                    receiptFileDataSource.deleteAttachmentFile(userId, relPath)
                }
                syncScheduler.scheduleUserSync(userId)
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Transaction not found for the current user."))
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException("Unable to delete transaction locally.", t))
        }
    }

    private fun escapeLikeQuery(query: String): String {
        if (query.isEmpty()) return ""
        return query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }
}
