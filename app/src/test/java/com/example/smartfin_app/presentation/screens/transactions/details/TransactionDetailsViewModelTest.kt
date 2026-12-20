package com.example.smartfin_app.presentation.screens.transactions.details

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.usecase.receipt.ObserveReceiptAttachmentUseCase
import com.example.smartfin_app.domain.usecase.sync.ObserveSyncOverviewUseCase
import com.example.smartfin_app.domain.usecase.sync.ResolveTransactionConflictUseCase
import com.example.smartfin_app.domain.usecase.transaction.DeleteTransactionUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetTransactionByIdUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeReceiptAttachmentRepository
import com.example.smartfin_app.testutil.FakeSyncRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val categoryRepository = FakeCategoryRepository()
    private val transactionRepository = FakeTransactionRepository()
    private val syncRepository = FakeSyncRepository()
    private val attachmentRepository = FakeReceiptAttachmentRepository(transactionRepository)

    private val userA = AuthUser("user-a", "a@smartfin.lk", "User A", isEmailVerified = true)
    private val userB = AuthUser("user-b", "b@smartfin.lk", "User B", isEmailVerified = true)

    private fun createViewModel(): TransactionDetailsViewModel {
        return TransactionDetailsViewModel(
            getTransactionByIdUseCase = GetTransactionByIdUseCase(
                authRepository,
                categoryRepository,
                transactionRepository
            ),
            deleteTransactionUseCase = DeleteTransactionUseCase(
                authRepository,
                transactionRepository
            ),
            observeSyncOverviewUseCase = ObserveSyncOverviewUseCase(
                authRepository,
                syncRepository
            ),
            resolveTransactionConflictUseCase = ResolveTransactionConflictUseCase(
                authRepository,
                syncRepository
            ),
            observeReceiptAttachmentUseCase = ObserveReceiptAttachmentUseCase(
                authRepository,
                attachmentRepository
            )
        )
    }

    @Test
    fun loadObserveAndDelete_respectsOwnershipAndEmitsDeletedEvent() = runTest {
        authRepository.setCurrentUser(userA)
        transactionRepository.seed(
            Transaction(
                id = "tx-1",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 850_00L,
                categoryId = "exp_transport",
                title = "PickMe Ride",
                description = "Office commute",
                paymentMethod = "Card",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 1L,
                updatedAt = 1L
            )
        )

        val viewModel = createViewModel()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.loadTransaction("tx-1")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.item)
        assertEquals("PickMe Ride", viewModel.uiState.value.item?.transaction?.title)

        // Switching to user B immediately hides user A's transaction.
        authRepository.setCurrentUser(userB)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.item)

        // Switch back to user A and delete via dialog confirmation.
        authRepository.setCurrentUser(userA)
        advanceUntilIdle()
        viewModel.requestDelete()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showDeleteDialog)

        viewModel.confirmDelete()
        advanceUntilIdle()

        assertEquals(1, transactionRepository.deleteCallCount)
        assertTrue(transactionRepository.snapshot().isEmpty())
        assertEquals(TransactionDetailsEvent.Deleted, viewModel.events.first())

        collector.cancel()
    }
}
