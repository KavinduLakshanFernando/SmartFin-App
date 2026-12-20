package com.example.smartfin_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartfin_app.data.local.entity.OutboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {

    @Query("SELECT * FROM outbox_operations WHERE userId = :userId ORDER BY createdAt ASC")
    suspend fun getAllForUser(userId: String): List<OutboxEntity>

    @Query("SELECT COUNT(*) FROM outbox_operations WHERE userId = :userId")
    fun observePendingCountForUser(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM outbox_operations WHERE userId = :userId")
    suspend fun countForUser(userId: String): Int

    @Query("SELECT COUNT(*) FROM outbox_operations WHERE userId = :userId AND lastError IS NOT NULL")
    fun observeFailedCountForUser(userId: String): Flow<Int>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM outbox_operations
            WHERE userId = :userId AND transactionId = :transactionId
        )
        """
    )
    suspend fun hasOperationsForTransaction(userId: String, transactionId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OutboxEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: OutboxEntity)

    @Query(
        """
        DELETE FROM outbox_operations
        WHERE userId = :userId AND transactionId = :transactionId AND inProgress = 0
        """
    )
    suspend fun deleteIdleForTransaction(userId: String, transactionId: String)

    @Query("DELETE FROM outbox_operations WHERE userId = :userId AND transactionId = :transactionId")
    suspend fun deleteAllForTransaction(userId: String, transactionId: String)

    @Query("DELETE FROM outbox_operations WHERE operationId = :operationId")
    suspend fun deleteByOperationId(operationId: String)

    @Query("UPDATE outbox_operations SET inProgress = :inProgress WHERE operationId = :operationId")
    suspend fun setInProgress(operationId: String, inProgress: Boolean)

    @Query("UPDATE outbox_operations SET inProgress = 0 WHERE userId = :userId")
    suspend fun resetInProgressForUser(userId: String)

    @Query(
        """
        UPDATE outbox_operations
        SET baseRemoteRevision = :baseRemoteRevision
        WHERE userId = :userId AND transactionId = :transactionId
        """
    )
    suspend fun updateBaseRemoteRevisionForTransaction(
        userId: String,
        transactionId: String,
        baseRemoteRevision: Long
    )

    @Query(
        """
        UPDATE outbox_operations
        SET retryCount = :retryCount,
            lastError = :lastError,
            inProgress = 0
        WHERE operationId = :operationId
        """
    )
    suspend fun recordFailure(operationId: String, retryCount: Int, lastError: String?)
}
