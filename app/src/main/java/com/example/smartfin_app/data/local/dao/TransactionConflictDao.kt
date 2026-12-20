package com.example.smartfin_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartfin_app.data.local.entity.TransactionConflictEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionConflictDao {

    @Query("SELECT * FROM transaction_conflicts WHERE userId = :userId ORDER BY detectedAt DESC")
    fun observeForUser(userId: String): Flow<List<TransactionConflictEntity>>

    @Query("SELECT * FROM transaction_conflicts WHERE userId = :userId ORDER BY detectedAt DESC")
    suspend fun getForUser(userId: String): List<TransactionConflictEntity>

    @Query(
        """
        SELECT * FROM transaction_conflicts
        WHERE userId = :userId AND transactionId = :transactionId
        LIMIT 1
        """
    )
    suspend fun getByTransactionId(userId: String, transactionId: String): TransactionConflictEntity?

    @Query("SELECT COUNT(*) FROM transaction_conflicts WHERE userId = :userId")
    fun observeCountForUser(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionConflictEntity)

    @Query(
        """
        DELETE FROM transaction_conflicts
        WHERE userId = :userId AND transactionId = :transactionId
        """
    )
    suspend fun deleteForTransaction(userId: String, transactionId: String)
}
