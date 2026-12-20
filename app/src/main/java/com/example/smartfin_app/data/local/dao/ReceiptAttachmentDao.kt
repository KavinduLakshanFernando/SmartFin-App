package com.example.smartfin_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartfin_app.data.local.entity.ReceiptAttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceiptAttachmentDao {

    @Query(
        """
        SELECT * FROM receipt_attachments
        WHERE userId = :userId AND transactionId = :transactionId
        ORDER BY createdAt DESC
        LIMIT 1
        """
    )
    fun observeByTransactionId(userId: String, transactionId: String): Flow<ReceiptAttachmentEntity?>

    @Query(
        """
        SELECT * FROM receipt_attachments
        WHERE userId = :userId AND transactionId = :transactionId
        ORDER BY createdAt DESC
        LIMIT 1
        """
    )
    suspend fun getByTransactionId(userId: String, transactionId: String): ReceiptAttachmentEntity?

    @Query(
        """
        SELECT * FROM receipt_attachments
        WHERE userId = :userId AND transactionId = :transactionId
        """
    )
    suspend fun getAllByTransactionId(userId: String, transactionId: String): List<ReceiptAttachmentEntity>

    @Query(
        """
        SELECT * FROM receipt_attachments
        WHERE userId = :userId AND imageHash = :imageHash
        ORDER BY createdAt DESC
        LIMIT 1
        """
    )
    suspend fun findByImageHash(userId: String, imageHash: String): ReceiptAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReceiptAttachmentEntity)

    @Query(
        """
        DELETE FROM receipt_attachments
        WHERE userId = :userId AND transactionId = :transactionId
        """
    )
    suspend fun deleteByTransactionId(userId: String, transactionId: String): Int
}
