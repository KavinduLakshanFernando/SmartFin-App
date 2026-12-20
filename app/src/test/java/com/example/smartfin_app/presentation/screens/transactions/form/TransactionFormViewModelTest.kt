package com.example.smartfin_app.presentation.screens.transactions.form

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.ReceiptFormDraft
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.AttachReceiptToExistingTransactionUseCase
import com.example.smartfin_app.domain.usecase.receipt.SaveConfirmedReceiptExpenseUseCase
import com.example.smartfin_app.domain.usecase.transaction.AddTransactionUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetTransactionByIdUseCase
import com.example.smartfin_app.domain.usecase.transaction.UpdateTransactionUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeReceiptAttachmentRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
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
class TransactionFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val categoryRepository = FakeCategoryRepository()
    private val transactionRepository = FakeTransactionRepository()
    private val attachmentRepository = FakeReceiptAttachmentRepository(transactionRepository)

    private val user = AuthUser("u1", "u1@smartfin.lk", "Kavindu", isEmailVerified = true)

    private fun createViewModel(): TransactionFormViewModel {
        return TransactionFormViewModel(
            addTransactionUseCase = AddTransactionUseCase(authRepository, categoryRepository, transactionRepository),
            updateTransactionUseCase = UpdateTransactionUseCase(authRepository, categoryRepository, transactionRepository),
            getTransactionByIdUseCase = GetTransactionByIdUseCase(authRepository, categoryRepository, transactionRepository),
            getCategoriesUseCase = GetCategoriesUseCase(categoryRepository),
            saveConfirmedReceiptExpenseUseCase = SaveConfirmedReceiptExpenseUseCase(
                authRepository,
                categoryRepository,
                attachmentRepository
            ),
            attachReceiptToExistingTransactionUseCase = AttachReceiptToExistingTransactionUseCase(
                authRepository,
                attachmentRepository
            )
        )
    }

    @Test
    fun submitInvalidForm_showsInlineValidationErrorsAndDoesNotCallRepository() = runTest {
        authRepository.setCurrentUser(user)
        val viewModel = createViewModel()
        viewModel.initializeForAdd(TransactionType.EXPENSE)
        advanceUntilIdle()

        viewModel.submit()

        val state = viewModel.uiState.value
        assertNotNull(state.amountError)
        assertNotNull(state.titleError)
        assertNotNull(state.categoryError)
        assertEquals(0, transactionRepository.addCallCount)
    }

    @Test
    fun duplicateSubmissions_areIgnoredWhileSavingAndValuesPersistOnFailure() = runTest {
        authRepository.setCurrentUser(user)
        val viewModel = createViewModel()
        viewModel.initializeForAdd(TransactionType.EXPENSE)
        advanceUntilIdle()

        viewModel.onAmountChange("1500.50")
        viewModel.onTitleChange("Groceries")
        viewModel.onCategorySelected(DefaultCategories.findById("exp_groceries")!!)

        val gate = CompletableDeferred<Unit>()
        transactionRepository.pendingGate = gate
        transactionRepository.nextAddResult = Result.failure(IllegalStateException("Disk full"))

        viewModel.submit()
        viewModel.submit()
        assertTrue(viewModel.uiState.value.isSubmitting)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, transactionRepository.addCallCount)
        assertEquals("Disk full", viewModel.uiState.value.submitError)
        assertEquals("Groceries", viewModel.uiState.value.title)
        assertEquals("1500.50", viewModel.uiState.value.amountInput)
    }

    @Test
    fun addAndEditTransaction_savesValidRecordsWithoutDuplicating() = runTest {
        authRepository.setCurrentUser(user)
        val viewModel = createViewModel()
        viewModel.initializeForAdd(TransactionType.INCOME)
        advanceUntilIdle()

        viewModel.onAmountChange("125000.00")
        viewModel.onTitleChange("Salary")
        viewModel.onCategorySelected(DefaultCategories.findById("inc_salary")!!)
        viewModel.onDateSelected(LocalDate.of(2026, 12, 20))
        viewModel.submit()
        advanceUntilIdle()

        val savedEvent = viewModel.events.first() as TransactionFormEvent.Saved
        assertEquals(1, transactionRepository.snapshot().size)
        val created: Transaction = transactionRepository.snapshot().first()
        assertEquals(savedEvent.transactionId, created.id)
        assertEquals(12500000L, created.amountMinor)

        val editViewModel = createViewModel()
        editViewModel.initializeForEdit(created.id)
        advanceUntilIdle()
        assertEquals("Salary", editViewModel.uiState.value.title)
        assertEquals("125000.00", editViewModel.uiState.value.amountInput)
        assertNull(editViewModel.uiState.value.notFoundError)

        editViewModel.onTitleChange("Updated Salary")
        editViewModel.onAmountChange("130000.00")
        editViewModel.submit()
        advanceUntilIdle()

        assertEquals(1, transactionRepository.snapshot().size)
        assertEquals("Updated Salary", transactionRepository.snapshot().first().title)
        assertEquals(13000000L, transactionRepository.snapshot().first().amountMinor)
    }

    @Test
    fun applyReceiptDraft_populatesExpenseFormAndSavesAtomicAttachmentWithoutDuplication() = runTest {
        authRepository.setCurrentUser(user)
        val viewModel = createViewModel()
        viewModel.initializeForAdd(TransactionType.EXPENSE)
        advanceUntilIdle()

        val staged = StagedReceiptImage("st-1", "receipt_staging/u1/s.jpg", "image/jpeg", 120_000L, "hash123", 800, 1200)
        viewModel.applyReceiptDraft(
            ReceiptFormDraft(
                merchantName = "Keells Super",
                amountInput = "4250.00",
                transactionDate = LocalDate.of(2026, 12, 20),
                categoryId = "exp_groceries",
                paymentMethod = "Card",
                description = "Receipt #K-104",
                stagedImage = staged
            )
        )

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(1, attachmentRepository.saveWithAttachmentCallCount)
        assertEquals(1, transactionRepository.snapshot().size)
        assertEquals(1, attachmentRepository.snapshot().size)
        assertEquals("Keells Super", transactionRepository.snapshot().first().title)
    }
}
