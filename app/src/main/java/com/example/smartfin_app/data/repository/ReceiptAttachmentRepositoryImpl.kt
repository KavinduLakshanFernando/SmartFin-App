package com.example.smartfin_app.data.repository

import androidx.room.withTransaction
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.ReceiptAttachmentDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.entity.OutboxEntity
import com.example.smartfin_app.data.local.entity.ReceiptAttachmentEntity
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.data.mapper.OutboxPayloadSerializer
import com.example.smartfin_app.data.mapper.ReceiptAttachmentMapper
import com.example.smartfin_app.data.mapper.TransactionMapper
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.receipt.DuplicateReceiptCheckResult
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.repository.ReceiptAttachmentRepository
import com.example.smartfin_app.domain.repository.SyncScheduler
import java.io.File
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ReceiptAttachmentRepositoryImpl @Inject constructor(
    private val database: SmartFinDatabase,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val outboxDao: OutboxDao,
    private val receiptAttachmentDao: ReceiptAttachmentDao,
    private val receiptFileDataSource: ReceiptFileDataSource,
    private val syncScheduler: SyncScheduler
) : ReceiptAttachmentRepository {

    override fun observeAttachmentForTransaction(
        userId: String,
        transactionId: String
    ): Flow<ReceiptAttachment?> {
        return receiptAttachmentDao.observeByTransactionId(userId, transactionId)
            .map { entity -> entity?.let(ReceiptAttachmentMapper::toDomain) }
    }

    override suspend fun getAttachmentForTransaction(
        userId: String,
        transactionId: String
    ): ReceiptAttachment? {
        return receiptAttachmentDao.getByTransactionId(userId, transactionId)
            ?.let(ReceiptAttachmentMapper::toDomain)
    }

    override suspend fun checkDuplicates(
        userId: String,
        imageHash: String,
        merchantName: String,
        transactionDate: LocalDate,
        amountMinor: Long
    ): DuplicateReceiptCheckResult {
        val identical = if (imageHash.isNotBlank()) {
            receiptAttachmentDao.findByImageHash(userId, imageHash)?.let(ReceiptAttachmentMapper::toDomain)
        } else {
            null
        }

        val normalizedMerchant = merchantName.trim().lowercase(Locale.ENGLISH)
        val candidates = if (amountMinor > 0L) {
            transactionDao.getByAmountAndDateRangeForUser(
                userId = userId,
                amountMinor = amountMinor,
                startDate = transactionDate.minusDays(1),
                endDate = transactionDate.plusDays(1)
            )
        } else {
            emptyList()
        }

        val similar = candidates
            .map(TransactionMapper::toDomain)
            .filter { tx ->
                tx.id != identical?.transactionId && (
                    normalizedMerchant.isEmpty() ||
                        tx.title.lowercase(Locale.ENGLISH).contains(normalizedMerchant) ||
                        normalizedMerchant.contains(tx.title.lowercase(Locale.ENGLISH))
                    )
            }

        return DuplicateReceiptCheckResult(
            identicalImageMatch = identical,
            similarTransactionMatches = similar
        )
    }

    override suspend fun saveConfirmedExpenseWithAttachment(
        transaction: Transaction,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment> {
        val attachmentId = UUID.randomUUID().toString()
        var promotedRelativePath: String? = null
        return try {
            promotedRelativePath = receiptFileDataSource.promoteStagedToPermanent(
                userId = transaction.userId,
                stagedImage = stagedImage,
                attachmentId = attachmentId
            )

            val attachmentEntity = ReceiptAttachmentEntity(
                id = attachmentId,
                transactionId = transaction.id,
                userId = transaction.userId,
                relativeFilePath = promotedRelativePath,
                mimeType = stagedImage.mimeType,
                fileSize = stagedImage.fileSize,
                imageHash = stagedImage.imageHash,
                createdAt = transaction.createdAt
            )

            database.withTransaction {
                categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))
                val pendingTx = TransactionMapper.toEntity(transaction).copy(
                    syncStatus = SyncStatus.PENDING,
                    remoteRevision = 0L,
                    localVersion = 1L,
                    isDeleted = false,
                    deletedAt = null,
                    lastSyncedAt = null
                )
                transactionDao.insert(pendingTx)
                outboxDao.upsert(
                    OutboxEntity(
                        operationId = UUID.randomUUID().toString(),
                        userId = pendingTx.userId,
                        transactionId = pendingTx.id,
                        operationType = OutboxOperationType.UPSERT,
                        localVersion = pendingTx.localVersion,
                        baseRemoteRevision = pendingTx.remoteRevision,
                        payload = OutboxPayloadSerializer.encodeEntity(pendingTx),
                        createdAt = pendingTx.createdAt
                    )
                )
                receiptAttachmentDao.insert(attachmentEntity)
            }

            syncScheduler.scheduleUserSync(transaction.userId)
            Result.success(ReceiptAttachmentMapper.toDomain(attachmentEntity))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            // Prevent orphan attachment file if atomic DB write fails.
            receiptFileDataSource.deleteAttachmentFile(transaction.userId, promotedRelativePath)
            Result.failure(
                IllegalStateException("Unable to save confirmed expense and receipt.", t)
            )
        }
    }

    override suspend fun attachReceiptToTransaction(
        userId: String,
        transactionId: String,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment> {
        val attachmentId = UUID.randomUUID().toString()
        var promotedPath: String? = null
        return try {
            val previousAttachments = receiptAttachmentDao.getAllByTransactionId(userId, transactionId)
            promotedPath = receiptFileDataSource.promoteStagedToPermanent(
                userId = userId,
                stagedImage = stagedImage,
                attachmentId = attachmentId
            )

            val newEntity = ReceiptAttachmentEntity(
                id = attachmentId,
                transactionId = transactionId,
                userId = userId,
                relativeFilePath = promotedPath,
                mimeType = stagedImage.mimeType,
                fileSize = stagedImage.fileSize,
                imageHash = stagedImage.imageHash,
                createdAt = System.currentTimeMillis()
            )

            database.withTransaction {
                receiptAttachmentDao.deleteByTransactionId(userId, transactionId)
                receiptAttachmentDao.insert(newEntity)
            }

            previousAttachments.forEach { old ->
                receiptFileDataSource.deleteAttachmentFile(userId, old.relativeFilePath)
            }

            Result.success(ReceiptAttachmentMapper.toDomain(newEntity))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            receiptFileDataSource.deleteAttachmentFile(userId, promotedPath)
            Result.failure(
                IllegalStateException("Unable to attach receipt image to transaction.", t)
            )
        }
    }

    override suspend fun deleteAttachmentForTransaction(userId: String, transactionId: String) {
        val existing = receiptAttachmentDao.getAllByTransactionId(userId, transactionId)
        receiptAttachmentDao.deleteByTransactionId(userId, transactionId)
        existing.forEach { attachment ->
            receiptFileDataSource.deleteAttachmentFile(userId, attachment.relativeFilePath)
        }
    }

    override fun resolveAttachmentFile(userId: String, relativeFilePath: String): File? {
        return receiptFileDataSource.resolveAttachmentFile(userId, relativeFilePath)
    }
}
