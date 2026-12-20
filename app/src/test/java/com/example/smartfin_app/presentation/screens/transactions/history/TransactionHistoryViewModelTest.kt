package com.example.smartfin_app.presentation.screens.transactions.history

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveTransactionsUseCase
import com.example.smartfin_app.presentation.components.DateRangePreset
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val categoryRepository = FakeCategoryRepository()
    private val transactionRepository = FakeTransactionRepository()

    private val userA = AuthUser("user-a", "a@smartfin.lk", "User A", isEmailVerified = true)
    private val userB = AuthUser("user-b", "b@smartfin.lk", "User B", isEmailVerified = true)

    private fun createViewModel(): TransactionHistoryViewModel {
        return TransactionHistoryViewModel(
            observeTransactionsUseCase = ObserveTransactionsUseCase(
                authRepository,
                categoryRepository,
                transactionRepository
            ),
            getCategoriesUseCase = GetCategoriesUseCase(authRepository, categoryRepository),
            observeAuthStateUseCase = ObserveAuthStateUseCase(authRepository)
        )
    }

    @Test
    fun filtersSearchSortAndGrouping_workAcrossTransactionsAndResetOnAccountSwitch() = runTest {
        authRepository.setCurrentUser(userA)
        val today = LocalDate.now()
        transactionRepository.seed(
            Transaction(
                id = "1",
                userId = userA.uid,
                type = TransactionType.INCOME,
                amountMinor = 150_000_00L,
                categoryId = "inc_salary",
                title = "Salary Deposit",
                description = "Monthly payroll",
                paymentMethod = "Bank Transfer",
                transactionDate = today,
                createdAt = 10L,
                updatedAt = 10L
            ),
            Transaction(
                id = "2",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 2_500_00L,
                categoryId = "exp_food",
                title = "Lunch at Cafe",
                description = "Team meal",
                paymentMethod = "Card",
                transactionDate = today.minusDays(1),
                createdAt = 20L,
                updatedAt = 20L
            ),
            Transaction(
                id = "3",
                userId = userB.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 999_00L,
                categoryId = "exp_shopping",
                title = "User B Jacket",
                description = null,
                paymentMethod = "Cash",
                transactionDate = today,
                createdAt = 30L,
                updatedAt = 30L
            )
        )

        val viewModel = createViewModel()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.transactions.size)
        assertEquals(150_000_00L, viewModel.uiState.value.totalIncomeMinor)
        assertEquals(2_500_00L, viewModel.uiState.value.totalExpenseMinor)
        assertEquals(2, viewModel.uiState.value.groupedTransactions.size)
        assertEquals("TODAY", viewModel.uiState.value.groupedTransactions.first().label)
        assertEquals("YESTERDAY", viewModel.uiState.value.groupedTransactions.last().label)

        viewModel.onSearchQueryChange("Cafe")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("2", viewModel.uiState.value.transactions.first().transaction.id)

        viewModel.clearFilters()
        viewModel.onTypeSelected(TransactionType.INCOME)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("1", viewModel.uiState.value.transactions.first().transaction.id)

        viewModel.clearFilters()
        viewModel.onCustomDateRangeSelected(today.minusDays(2), today.minusDays(1))
        advanceUntilIdle()
        assertEquals(DateRangePreset.CUSTOM, viewModel.uiState.value.dateRangePreset)
        assertEquals(1, viewModel.uiState.value.transactions.size)

        viewModel.clearFilters()
        viewModel.toggleSortOrder()
        advanceUntilIdle()
        assertEquals(TransactionSortOrder.OLDEST_FIRST, viewModel.uiState.value.sortOrder)
        assertEquals("2", viewModel.uiState.value.transactions.first().transaction.id)

        authRepository.setCurrentUser(userB)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("3", viewModel.uiState.value.transactions.first().transaction.id)

        authRepository.setCurrentUser(null)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.transactions.isEmpty())

        collector.cancel()
    }
}
