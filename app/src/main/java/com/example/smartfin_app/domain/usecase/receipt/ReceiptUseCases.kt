package com.example.smartfin_app.domain.usecase.receipt

import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.domain.model.AuthFailureException
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.DuplicateReceiptCheckResult
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.repository.AuthRepository
import com.example.smartfin_app.domain.repository.CategoryRepository
import com.example.smartfin_app.domain.repository.ReceiptAttachmentRepository
import com.example.smartfin_app.domain.repository.ReceiptRepository
import java.io.File
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class StageReceiptImageUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val receiptRepository: ReceiptRepository
) {
    suspend fun fromUriString(uriString: String): Result<StagedReceiptImage> {
        val user = requireVerifiedUser() ?: return Result.failure(unverifiedException())
        return receiptRepository.stageFromUriString(user.uid, uriString)
    }

    suspend fun fromCapturedFile(tempFile: File): Result<StagedReceiptImage> {
        val user = requireVerifiedUser() ?: return Result.failure(unverifiedException())
        return receiptRepository.stageCapturedFile(user.uid, tempFile)
    }

    suspend fun rotate(stagedImage: StagedReceiptImage, deltaDegrees: Int = 90): Result<StagedReceiptImage> {
        val user = requireVerifiedUser() ?: return Result.failure(unverifiedException())
        return receiptRepository.rotateStagedImage(user.uid, stagedImage, deltaDegrees)
    }

    suspend fun discard(stagingRelativePath: String?) {
        val user = authRepository.currentUser() ?: return
        receiptRepository.discardStagedImage(user.uid, stagingRelativePath)
    }

    suspend fun clearAllForCurrentUser() {
        val user = authRepository.currentUser() ?: return
        receiptRepository.clearAllStaging(user.uid)
    }

    fun resolveStagedFile(stagingRelativePath: String): File? {
        val user = requireVerifiedUser() ?: return null
        return receiptRepository.resolveStagedFile(user.uid, stagingRelativePath)
    }

    fun createCameraTempFile(): File? {
        val user = requireVerifiedUser() ?: return null
        return receiptRepository.createCameraCaptureTempFile(user.uid)
    }

    private fun requireVerifiedUser() =
        authRepository.currentUser()?.takeIf { it.isEmailVerified }

    private fun unverifiedException() = AuthFailureException(
        message = "Please sign in with a verified account to scan receipts.",
        isRequiresReauth = true
    )
}

class ScanReceiptUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val receiptRepository: ReceiptRepository
) {
    suspend operator fun invoke(stagedImage: StagedReceiptImage): Result<ReceiptScanResult> {
        val user = authRepository.currentUser()
        if (user == null || !user.isEmailVerified) {
            return Result.failure(
                AuthFailureException(
                    message = "Please sign in with a verified account to scan receipts.",
                    isRequiresReauth = true
                )
            )
        }
        return receiptRepository.scanStagedImage(user.uid, stagedImage)
    }
}

class CheckDuplicateReceiptUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val attachmentRepository: ReceiptAttachmentRepository
) {
    suspend operator fun invoke(
        imageHash: String,
        merchantName: String,
        transactionDate: LocalDate,
        amountInput: String
    ): DuplicateReceiptCheckResult {
        val user = authRepository.currentUser()?.takeIf { it.isEmailVerified }
            ?: return DuplicateReceiptCheckResult()
        val amountMinor = CurrencyUtils.parseLkrToMinor(amountInput) ?: 0L
        return attachmentRepository.checkDuplicates(
            userId = user.uid,
            imageHash = imageHash,
            merchantName = merchantName,
            transactionDate = transactionDate,
            amountMinor = amountMinor
        )
    }
}

class SaveConfirmedReceiptExpenseUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val categoryRepository: CategoryRepository,
    private val attachmentRepository: ReceiptAttachmentRepository
) {
    suspend operator fun invoke(
        title: String,
        amountInput: String,
        categoryId: String,
        transactionDate: LocalDate,
        paymentMethod: String?,
        description: String?,
        stagedImage: StagedReceiptImage
    ): Result<Transaction> {
        val user = authRepository.currentUser()
        if (user == null || !user.isEmailVerified) {
            return Result.failure(
                AuthFailureException(
                    message = "Please sign in with a verified account to save receipts.",
                    isRequiresReauth = true
                )
            )
        }

        TransactionValidator.validateTitle(title)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        TransactionValidator.validateAmountInput(amountInput)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val amountMinor = CurrencyUtils.parseLkrToMinor(amountInput)
            ?: return Result.failure(IllegalArgumentException("Enter a valid LKR amount greater than 0."))

        TransactionValidator.validateDate(transactionDate)?.let {
            return Result.failure(IllegalArgumentException(it))
        }

        val trimmedDescription = description?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedDescription != null) {
            TransactionValidator.validateDescription(trimmedDescription)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
        }

        val trimmedPaymentMethod = paymentMethod?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedPaymentMethod != null) {
            TransactionValidator.validatePaymentMethod(trimmedPaymentMethod)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
        }

        val category = categoryRepository.getCategoryById(categoryId)
        TransactionValidator.validateCategory(category, TransactionType.EXPENSE)?.let {
            return Result.failure(IllegalArgumentException(it))
        }

        val now = System.currentTimeMillis()
        val transaction = Transaction(
            id = UUID.randomUUID().toString(),
            userId = user.uid,
            type = TransactionType.EXPENSE,
            amountMinor = amountMinor,
            categoryId = categoryId,
            title = title.trim(),
            description = trimmedDescription,
            paymentMethod = trimmedPaymentMethod,
            transactionDate = transactionDate,
            createdAt = now,
            updatedAt = now
        )

        return attachmentRepository.saveConfirmedExpenseWithAttachment(
            transaction = transaction,
            stagedImage = stagedImage
        ).map { transaction }
    }
}

class ObserveReceiptAttachmentUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val attachmentRepository: ReceiptAttachmentRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(transactionId: String): Flow<ReceiptAttachment?> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null || !user.isEmailVerified) {
                flowOf(null)
            } else {
                attachmentRepository.observeAttachmentForTransaction(user.uid, transactionId)
            }
        }
    }

    fun resolveReadableFile(relativeFilePath: String): File? {
        val user = authRepository.currentUser()?.takeIf { it.isEmailVerified } ?: return null
        return attachmentRepository.resolveAttachmentFile(user.uid, relativeFilePath)
    }
}

class AttachReceiptToExistingTransactionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val attachmentRepository: ReceiptAttachmentRepository
) {
    suspend operator fun invoke(
        transactionId: String,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptAttachment> {
        val user = authRepository.currentUser()
        if (user == null || !user.isEmailVerified) {
            return Result.failure(
                AuthFailureException(
                    message = "Please sign in with a verified account to attach receipts.",
                    isRequiresReauth = true
                )
            )
        }
        return attachmentRepository.attachReceiptToTransaction(
            userId = user.uid,
            transactionId = transactionId,
            stagedImage = stagedImage
        )
    }
}
