package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.receipt.DuplicateReceiptCheckResult
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface ReceiptAttachmentRepository {
    fun observeAttachmentForTransaction(userId: String, transactionId: String): Flow<ReceiptAttachment?>
    suspend fun getAttachmentForTransaction(userId: String, transactionId: String): ReceiptAttachment?
    suspend fun checkDuplicates(
        userId: String,
        imageHash: String,
        merchantName: String,
        transactionDate: LocalDate,
        amountMinor: Long
    ): DuplicateReceiptCheckResult

    suspend fun saveConfirmedExpenseWithAttachment(
        transaction: Transaction,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment>

    suspend fun attachReceiptToTransaction(
        userId: String,
        transactionId: String,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment>

    suspend fun deleteAttachmentForTransaction(userId: String, transactionId: String)
    fun resolveAttachmentFile(userId: String, relativeFilePath: String): File?
}
