package com.example.smartfin_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartfin_app.data.local.entity.TransactionEntity
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

data class CategoryTotalTuple(
    val categoryId: String,
    val totalMinor: Long,
    val transactionCount: Int
)

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT * FROM transactions
        WHERE userId = :userId
          AND isDeleted = 0
          AND (:type IS NULL OR type = :type)
          AND (:categoryId IS NULL OR categoryId = :categoryId)
          AND (:startDate IS NULL OR transactionDate >= :startDate)
          AND (:endDate IS NULL OR transactionDate <= :endDate)
          AND (
              :escapedSearchQuery = ''
              OR LOWER(title) LIKE '%' || LOWER(:escapedSearchQuery) || '%' ESCAPE '\'
              OR LOWER(COALESCE(description, '')) LIKE '%' || LOWER(:escapedSearchQuery) || '%' ESCAPE '\'
          )
        ORDER BY transactionDate DESC, createdAt DESC
        """
    )
    fun observeFilteredForUser(
        userId: String,
        type: TransactionType?,
        categoryId: String?,
        startDate: LocalDate?,
        endDate: LocalDate?,
        escapedSearchQuery: String
    ): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId AND isDeleted = 0 LIMIT 1")
    fun observeByIdForUser(userId: String, id: String): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId AND isDeleted = 0 LIMIT 1")
    suspend fun getByIdForUser(userId: String, id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getByIdIncludingDeletedForUser(userId: String, id: String): TransactionEntity?

    @Query(
        """
        SELECT * FROM transactions
        WHERE userId = :userId AND isDeleted = 0
        ORDER BY transactionDate DESC, createdAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentForUser(userId: String, limit: Int): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE userId = :userId
          AND isDeleted = 0
          AND type = :type
          AND transactionDate <= :endDate
        """
    )
    fun observeTotalByTypeThroughDate(
        userId: String,
        type: TransactionType,
        endDate: LocalDate
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE userId = :userId
          AND isDeleted = 0
          AND type = :type
          AND transactionDate BETWEEN :startDate AND :endDate
        """
    )
    fun observeTotalByTypeInRange(
        userId: String,
        type: TransactionType,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Long>

    @Query(
        """
        SELECT categoryId, COALESCE(SUM(amountMinor), 0) AS totalMinor, COUNT(*) AS transactionCount
        FROM transactions
        WHERE userId = :userId
          AND isDeleted = 0
          AND type = :type
          AND transactionDate BETWEEN :startDate AND :endDate
        GROUP BY categoryId
        ORDER BY totalMinor DESC
        """
    )
    fun observeCategoryTotalsInRange(
        userId: String,
        type: TransactionType,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<CategoryTotalTuple>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Query(
        """
        UPDATE transactions
        SET type = :type,
            amountMinor = :amountMinor,
            categoryId = :categoryId,
            title = :title,
            description = :description,
            paymentMethod = :paymentMethod,
            transactionDate = :transactionDate,
            updatedAt = :updatedAt,
            localVersion = :localVersion,
            syncStatus = :syncStatus
        WHERE id = :id AND userId = :userId AND isDeleted = 0
        """
    )
    suspend fun updateForUser(
        id: String,
        userId: String,
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        title: String,
        description: String?,
        paymentMethod: String?,
        transactionDate: LocalDate,
        updatedAt: Long,
        localVersion: Long,
        syncStatus: SyncStatus
    ): Int

    @Query(
        """
        UPDATE transactions
        SET isDeleted = 1,
            deletedAt = :deletedAt,
            updatedAt = :deletedAt,
            localVersion = :localVersion,
            syncStatus = :syncStatus
        WHERE id = :id AND userId = :userId AND isDeleted = 0
        """
    )
    suspend fun softDeleteForUser(
        userId: String,
        id: String,
        deletedAt: Long,
        localVersion: Long,
        syncStatus: SyncStatus
    ): Int

    @Query(
        """
        UPDATE transactions
        SET syncStatus = :syncStatus,
            remoteRevision = :remoteRevision,
            lastSyncedAt = :lastSyncedAt
        WHERE id = :id AND userId = :userId
        """
    )
    suspend fun updateSyncMetadataForUser(
        userId: String,
        id: String,
        syncStatus: SyncStatus,
        remoteRevision: Long,
        lastSyncedAt: Long?
    ): Int

    @Query(
        """
        UPDATE transactions
        SET syncStatus = :syncStatus
        WHERE id = :id AND userId = :userId
        """
    )
    suspend fun updateSyncStatusForUser(
        userId: String,
        id: String,
        syncStatus: SyncStatus
    ): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE userId = :userId AND syncStatus = :status")
    fun observeCountBySyncStatus(userId: String, status: SyncStatus): Flow<Int>

    @Query(
        """
        SELECT * FROM transactions
        WHERE userId = :userId
          AND isDeleted = 0
          AND amountMinor = :amountMinor
          AND transactionDate BETWEEN :startDate AND :endDate
        ORDER BY updatedAt DESC
        """
    )
    suspend fun getByAmountAndDateRangeForUser(
        userId: String,
        amountMinor: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE id = :id AND userId = :userId")
    suspend fun deleteForUser(userId: String, id: String): Int
}
