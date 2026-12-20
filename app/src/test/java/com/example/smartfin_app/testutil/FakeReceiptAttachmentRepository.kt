package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.receipt.DuplicateReceiptCheckResult
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.repository.ReceiptAttachmentRepository
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeReceiptAttachmentRepository(
    private val transactionRepository: FakeTransactionRepository? = null
) : ReceiptAttachmentRepository {

    private val attachmentsState = MutableStateFlow<List<ReceiptAttachment>>(emptyList())
    var nextSaveError: Throwable? = null
    var saveWithAttachmentCallCount = 0
        private set

    fun seedAttachments(vararg items: ReceiptAttachment) {
        attachmentsState.value = items.toList()
    }

    fun snapshot(): List<ReceiptAttachment> = attachmentsState.value

    override fun observeAttachmentForTransaction(
        userId: String,
        transactionId: String
    ): Flow<ReceiptAttachment?> {
        return attachmentsState.map { list ->
            list.find { it.userId == userId && it.transactionId == transactionId }
        }
    }

    override suspend fun getAttachmentForTransaction(
        userId: String,
        transactionId: String
    ): ReceiptAttachment? {
        return attachmentsState.value.find { it.userId == userId && it.transactionId == transactionId }
    }

    override suspend fun checkDuplicates(
        userId: String,
        imageHash: String,
        merchantName: String,
        transactionDate: LocalDate,
        amountMinor: Long
    ): DuplicateReceiptCheckResult {
        val identical = attachmentsState.value.find {
            it.userId == userId && it.imageHash == imageHash
        }
        val similar = transactionRepository?.snapshot()
            ?.filter {
                it.userId == userId &&
                    it.amountMinor == amountMinor &&
                    !it.transactionDate.isBefore(transactionDate.minusDays(1)) &&
                    !it.transactionDate.isAfter(transactionDate.plusDays(1)) &&
                    it.id != identical?.transactionId
            }
            .orEmpty()
        return DuplicateReceiptCheckResult(
            identicalImageMatch = identical,
            similarTransactionMatches = similar
        )
    }

    override suspend fun saveConfirmedExpenseWithAttachment(
        transaction: Transaction,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment> {
        saveWithAttachmentCallCount++
        nextSaveError?.let { return Result.failure(it) }
        transactionRepository?.addTransaction(transaction)
        val attachment = ReceiptAttachment(
            id = UUID.randomUUID().toString(),
            transactionId = transaction.id,
            userId = transaction.userId,
            relativeFilePath = "receipts/${transaction.userId}/${stagedImage.stagingId}.jpg",
            mimeType = stagedImage.mimeType,
            fileSize = stagedImage.fileSize,
            imageHash = stagedImage.imageHash,
            createdAt = transaction.createdAt
        )
        attachmentsState.value = attachmentsState.value + attachment
        return Result.success(attachment)
    }

    override suspend fun attachReceiptToTransaction(
        userId: String,
        transactionId: String,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment> {
        val attachment = ReceiptAttachment(
            id = UUID.randomUUID().toString(),
            transactionId = transactionId,
            userId = userId,
            relativeFilePath = "receipts/$userId/${stagedImage.stagingId}.jpg",
            mimeType = stagedImage.mimeType,
            fileSize = stagedImage.fileSize,
            imageHash = stagedImage.imageHash,
            createdAt = System.currentTimeMillis()
        )
        attachmentsState.value = attachmentsState.value
            .filterNot { it.userId == userId && it.transactionId == transactionId } + attachment
        return Result.success(attachment)
    }

    override suspend fun deleteAttachmentForTransaction(userId: String, transactionId: String) {
        attachmentsState.value = attachmentsState.value
            .filterNot { it.userId == userId && it.transactionId == transactionId }
    }

    override fun resolveAttachmentFile(userId: String, relativeFilePath: String): File? = null
}
