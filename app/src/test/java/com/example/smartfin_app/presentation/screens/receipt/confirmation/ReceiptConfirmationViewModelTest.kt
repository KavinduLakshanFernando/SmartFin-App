package com.example.smartfin_app.presentation.screens.receipt.confirmation

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.ParsedReceipt
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.CheckDuplicateReceiptUseCase
import com.example.smartfin_app.domain.usecase.receipt.SaveConfirmedReceiptExpenseUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeReceiptAttachmentRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiptConfirmationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val categoryRepository = FakeCategoryRepository()
    private val transactionRepository = FakeTransactionRepository()
    private val attachmentRepository = FakeReceiptAttachmentRepository(transactionRepository)

    private val user = AuthUser("user-a", "a@smartfin.lk", "User A", isEmailVerified = true)
    private val staged = StagedReceiptImage("st-1", "receipt_staging/user-a/st-1.jpg", "image/jpeg", 150_000L, "hash-xyz", 1000, 1500)

    private fun createViewModel(): ReceiptConfirmationViewModel {
        return ReceiptConfirmationViewModel(
            getCategoriesUseCase = GetCategoriesUseCase(categoryRepository),
            checkDuplicateReceiptUseCase = CheckDuplicateReceiptUseCase(authRepository, attachmentRepository),
            saveConfirmedReceiptExpenseUseCase = SaveConfirmedReceiptExpenseUseCase(
                authRepository,
                categoryRepository,
                attachmentRepository
            )
        )
    }

    private fun sampleScanResult(): ReceiptScanResult {
        return ReceiptScanResult(
            stagedImage = staged,
            ocrResult = ReceiptOcrResult("KEELLS\nTOTAL 4250.00", emptyList(), emptyList()),
            parsedReceipt = ParsedReceipt(
                merchantName = "Keells Super",
                receiptDate = LocalDate.of(2026, 12, 20),
                totalAmountMinor = 425000L,
                amountInput = "4250.00",
                receiptNumber = "K-101",
                detectedCurrency = "LKR",
                suggestedPaymentMethod = "Card",
                suggestedCategoryId = "exp_groceries",
                categorySuggestionReason = "Rule-based keyword match: 'keells'"
            )
        )
    }

    @Test
    fun confirmAndSave_validatesFields_warnsOnDuplicate_andSavesAtomicallyOnce() = runTest {
        authRepository.setCurrentUser(user)
        attachmentRepository.seedAttachments(
            ReceiptAttachment(
                id = "att-existing",
                transactionId = "tx-existing",
                userId = user.uid,
                relativeFilePath = "receipts/user-a/old.jpg",
                mimeType = "image/jpeg",
                fileSize = 150_000L,
                imageHash = "hash-xyz",
                createdAt = 50L
            )
        )

        val viewModel = createViewModel()
        viewModel.initializeFromScan(sampleScanResult(), returnToForm = false)
        advanceUntilIdle()

        // Invalid merchant triggers validation without saving
        viewModel.onMerchantChange("")
        viewModel.confirmAndSave()
        assertNotNull(viewModel.uiState.value.merchantError)
        assertEquals(0, attachmentRepository.saveWithAttachmentCallCount)

        // Restore valid merchant -> triggers duplicate warning first
        viewModel.onMerchantChange("Keells Super")
        viewModel.confirmAndSave(bypassDuplicateWarning = false)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.duplicateWarning?.hasWarning == true)
        assertEquals(0, attachmentRepository.saveWithAttachmentCallCount)

        // User explicitly confirms Save Anyway -> saves 1 transaction + 1 attachment
        viewModel.confirmAndSave(bypassDuplicateWarning = true)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.duplicateWarning)
        assertEquals(1, attachmentRepository.saveWithAttachmentCallCount)
        assertEquals(1, transactionRepository.snapshot().size)
        assertEquals(TransactionType.EXPENSE, transactionRepository.snapshot().first().type)
        val event = viewModel.events.first() as ReceiptConfirmationEvent.SavedTransaction
        assertEquals(transactionRepository.snapshot().first().id, event.transactionId)
    }

    @Test
    fun returnToFormMode_emitsDraftWithoutCreatingTransactionInRepository() = runTest {
        authRepository.setCurrentUser(user)
        val viewModel = createViewModel()
        viewModel.initializeFromScan(sampleScanResult(), returnToForm = true)
        advanceUntilIdle()

        viewModel.onAmountChange("4300.00")
        viewModel.confirmAndSave()
        advanceUntilIdle()

        assertEquals(0, transactionRepository.snapshot().size)
        assertEquals(0, attachmentRepository.saveWithAttachmentCallCount)
        val event = viewModel.events.first() as ReceiptConfirmationEvent.ApplyToExistingForm
        assertEquals("4300.00", event.draft.amountInput)
        assertEquals("Keells Super", event.draft.merchantName)
    }
}
