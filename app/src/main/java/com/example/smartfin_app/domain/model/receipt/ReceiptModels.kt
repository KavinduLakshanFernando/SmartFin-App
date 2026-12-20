package com.example.smartfin_app.domain.model.receipt

import com.example.smartfin_app.domain.model.Transaction
import java.time.LocalDate

data class OcrBoundingBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class OcrTextLine(
    val text: String,
    val boundingBox: OcrBoundingBox? = null
)

data class OcrTextBlock(
    val text: String,
    val lines: List<OcrTextLine>,
    val boundingBox: OcrBoundingBox? = null
)

data class ReceiptOcrResult(
    val rawText: String,
    val blocks: List<OcrTextBlock>,
    val lines: List<OcrTextLine>
)

enum class ReceiptFieldUncertainty {
    AMOUNT_MISSING,
    AMOUNT_MULTIPLE_CANDIDATES,
    FOREIGN_CURRENCY,
    DATE_MISSING,
    DATE_AMBIGUOUS,
    MERCHANT_MISSING,
    NO_TEXT_DETECTED
}

data class ParsedReceipt(
    val merchantName: String?,
    val receiptDate: LocalDate?,
    val totalAmountMinor: Long?,
    val amountInput: String?,
    val receiptNumber: String?,
    val detectedCurrency: String?,
    val suggestedPaymentMethod: String?,
    val suggestedCategoryId: String?,
    val categorySuggestionReason: String?,
    val uncertainties: Set<ReceiptFieldUncertainty> = emptySet()
)

data class StagedReceiptImage(
    val stagingId: String,
    val stagingRelativePath: String,
    val mimeType: String,
    val fileSize: Long,
    val imageHash: String,
    val widthPx: Int,
    val heightPx: Int,
    val rotationDegrees: Int = 0
)

data class ReceiptScanResult(
    val stagedImage: StagedReceiptImage,
    val ocrResult: ReceiptOcrResult,
    val parsedReceipt: ParsedReceipt
)

data class ReceiptAttachment(
    val id: String,
    val transactionId: String,
    val userId: String,
    val relativeFilePath: String,
    val mimeType: String,
    val fileSize: Long,
    val imageHash: String,
    val createdAt: Long
)

data class DuplicateReceiptCheckResult(
    val identicalImageMatch: ReceiptAttachment? = null,
    val similarTransactionMatches: List<Transaction> = emptyList()
) {
    val hasWarning: Boolean
        get() = identicalImageMatch != null || similarTransactionMatches.isNotEmpty()
}

data class ReceiptFormDraft(
    val merchantName: String,
    val amountInput: String,
    val transactionDate: LocalDate?,
    val categoryId: String?,
    val paymentMethod: String?,
    val description: String?,
    val stagedImage: StagedReceiptImage
)
