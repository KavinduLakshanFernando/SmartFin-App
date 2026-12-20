package com.example.smartfin_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartfin_app.data.local.entity.TransactionEntity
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

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    fun observeByIdForUser(userId: String, id: String): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getByIdForUser(userId: String, id: String): TransactionEntity?

    @Query(
        """
        SELECT * FROM transactions
        WHERE userId = :userId
        ORDER BY transactionDate DESC, createdAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentForUser(userId: String, limit: Int): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE userId = :userId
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
            updatedAt = :updatedAt
        WHERE id = :id AND userId = :userId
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
        updatedAt: Long
    ): Int

    @Query("DELETE FROM transactions WHERE id = :id AND userId = :userId")
    suspend fun deleteForUser(userId: String, id: String): Int
}
