package com.example.smartfin_app.presentation.screens.dashboard

import com.example.smartfin_app.di.WelcomeMessageProvider
import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.sync.ObserveSyncOverviewUseCase
import com.example.smartfin_app.domain.usecase.sync.ResolveTransactionConflictUseCase
import com.example.smartfin_app.domain.usecase.sync.TriggerManualSyncUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveCategoryExpensesUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveFinancialSummaryUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveRecentTransactionsUseCase
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeSyncRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import com.example.smartfin_app.testutil.MainDispatcherRule
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fakeAuthRepository = FakeAuthRepository()
    private val fakeCategoryRepository = FakeCategoryRepository()
    private val fakeTransactionRepository = FakeTransactionRepository()
    private val fakeSyncRepository = FakeSyncRepository()

    private fun createViewModel(): DashboardViewModel {
        return DashboardViewModel(
            welcomeMessageProvider = WelcomeMessageProvider(),
            observeAuthStateUseCase = ObserveAuthStateUseCase(fakeAuthRepository),
            logoutUseCase = LogoutUseCase(fakeAuthRepository),
            observeFinancialSummaryUseCase = ObserveFinancialSummaryUseCase(
                fakeAuthRepository,
                fakeTransactionRepository
            ),
            observeCategoryExpensesUseCase = ObserveCategoryExpensesUseCase(
                fakeAuthRepository,
                fakeTransactionRepository
            ),
            observeRecentTransactionsUseCase = ObserveRecentTransactionsUseCase(
                fakeAuthRepository,
                fakeCategoryRepository,
                fakeTransactionRepository
            ),
            observeSyncOverviewUseCase = ObserveSyncOverviewUseCase(
                fakeAuthRepository,
                fakeSyncRepository
            ),
            triggerManualSyncUseCase = TriggerManualSyncUseCase(
                fakeAuthRepository,
                fakeSyncRepository
            ),
            resolveTransactionConflictUseCase = ResolveTransactionConflictUseCase(
                fakeAuthRepository,
                fakeSyncRepository
            )
        )
    }

    @Test
    fun initialState_includesWelcomeMessageAndZeroCounter() {
        val viewModel = createViewModel()
        val state = viewModel.uiState.value
        assertTrue(state.welcomeMessage.contains("SmartFin"))
        assertEquals(0, state.demoTapCount)
        assertTrue(state.currencyLabel.contains("LKR"))
    }

    @Test
    fun incrementDemoCounter_updatesStateFlow() {
        val viewModel = createViewModel()
        viewModel.onAction(DashboardAction.IncrementDemoCounter)
        viewModel.onAction(DashboardAction.IncrementDemoCounter)

        assertEquals(2, viewModel.uiState.value.demoTapCount)
    }

    @Test
    fun resetDemoCounter_clearsCount() {
        val viewModel = createViewModel()
        viewModel.onAction(DashboardAction.IncrementDemoCounter)
        viewModel.onAction(DashboardAction.ResetDemoCounter)

        assertEquals(0, viewModel.uiState.value.demoTapCount)
    }

    @Test
    fun authenticatedUser_populatesDisplayNameAndEmail() = runTest {
        fakeAuthRepository.setCurrentUser(
            AuthUser(
                uid = "u1",
                email = "kavindu@smartfin.lk",
                displayName = "Kavindu Fernando",
                isEmailVerified = true
            )
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("Kavindu Fernando", viewModel.uiState.value.userDisplayName)
        assertEquals("kavindu@smartfin.lk", viewModel.uiState.value.userEmail)
    }

    @Test
    fun signOut_logsOutAndEmitsSignedOutEvent() = runTest {
        fakeAuthRepository.setCurrentUser(
            AuthUser(
                uid = "u1",
                email = "kavindu@smartfin.lk",
                displayName = "Kavindu Fernando",
                isEmailVerified = true
            )
        )
        val viewModel = createViewModel()
        viewModel.onAction(DashboardAction.SignOut)
        advanceUntilIdle()

        assertEquals(1, fakeAuthRepository.logoutCallCount)
        assertEquals(DashboardNavigationEvent.SignedOut, viewModel.events.first())
    }

    @Test
    fun productionState_neverUsesPreviewSampleData_andSupportsVisibilityAndSignOutDialog() {
        val viewModel = createViewModel()
        assertNull(viewModel.uiState.value.previewSample)
        assertTrue(viewModel.uiState.value.isBalanceVisible)

        viewModel.onAction(DashboardAction.ToggleBalanceVisibility)
        assertFalse(viewModel.uiState.value.isBalanceVisible)

        viewModel.onAction(DashboardAction.RequestSignOut)
        assertTrue(viewModel.uiState.value.showSignOutDialog)

        viewModel.onAction(DashboardAction.DismissSignOutDialog)
        assertFalse(viewModel.uiState.value.showSignOutDialog)
    }

    @Test
    fun realTransactions_updateSummaryCategoryOverviewMonthSelectorAndClearOnAccountSwitch() = runTest {
        val userA = AuthUser("u1", "u1@smartfin.lk", "User One", isEmailVerified = true)
        val userB = AuthUser("u2", "u2@smartfin.lk", "User Two", isEmailVerified = true)
        fakeAuthRepository.setCurrentUser(userA)

        fakeTransactionRepository.seed(
            Transaction(
                id = "a1",
                userId = userA.uid,
                type = TransactionType.INCOME,
                amountMinor = 200_000_00L,
                categoryId = "inc_salary",
                title = "Nov Salary",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 11, 25),
                createdAt = 1L,
                updatedAt = 1L
            ),
            Transaction(
                id = "a2",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 15_000_00L,
                categoryId = "exp_food",
                title = "Dec Dining",
                description = null,
                paymentMethod = "Card",
                transactionDate = LocalDate.of(2026, 12, 10),
                createdAt = 2L,
                updatedAt = 2L
            ),
            Transaction(
                id = "b1",
                userId = userB.uid,
                type = TransactionType.INCOME,
                amountMinor = 99_000_00L,
                categoryId = "inc_salary",
                title = "User B Income",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 12, 12),
                createdAt = 3L,
                updatedAt = 3L
            )
        )

        val viewModel = createViewModel()
        viewModel.onAction(DashboardAction.SelectMonth(YearMonth.of(2026, 12)))
        advanceUntilIdle()

        val decState = viewModel.uiState.value
        assertEquals(185_000_00L, decState.financialSummary.totalBalanceMinor)
        assertEquals(0L, decState.financialSummary.monthlyIncomeMinor)
        assertEquals(15_000_00L, decState.financialSummary.monthlyExpenseMinor)
        assertEquals(1, decState.categoryExpenses.size)
        assertEquals("exp_food", decState.categoryExpenses.first().category.id)
        assertEquals(2, decState.recentTransactions.size)

        viewModel.onAction(DashboardAction.SelectMonth(YearMonth.of(2026, 11)))
        advanceUntilIdle()
        val novState = viewModel.uiState.value
        assertEquals(200_000_00L, novState.financialSummary.totalBalanceMinor)
        assertEquals(200_000_00L, novState.financialSummary.monthlyIncomeMinor)
        assertEquals(0L, novState.financialSummary.monthlyExpenseMinor)
        assertTrue(novState.categoryExpenses.isEmpty())

        fakeAuthRepository.setCurrentUser(userB)
        viewModel.onAction(DashboardAction.SelectMonth(YearMonth.of(2026, 12)))
        advanceUntilIdle()
        assertEquals(99_000_00L, viewModel.uiState.value.financialSummary.totalBalanceMinor)
        assertEquals(listOf("b1"), viewModel.uiState.value.recentTransactions.map { it.transaction.id })

        fakeAuthRepository.setCurrentUser(null)
        advanceUntilIdle()
        assertEquals(0L, viewModel.uiState.value.financialSummary.totalBalanceMinor)
        assertTrue(viewModel.uiState.value.recentTransactions.isEmpty())
    }

    @Test
    fun syncNowAndResolveConflict_delegateToVerifiedSyncUseCases() = runTest {
        val verified = AuthUser("u1", "u1@smartfin.lk", "User One", isEmailVerified = true)
        fakeAuthRepository.setCurrentUser(verified)
        val viewModel = createViewModel()

        viewModel.onAction(DashboardAction.OpenSyncDetails)
        assertTrue(viewModel.uiState.value.showSyncDetailsSheet)

        viewModel.onAction(DashboardAction.SyncNow)
        viewModel.onAction(DashboardAction.ResolveConflict("tx-99", ConflictResolution.KEEP_LOCAL))
        advanceUntilIdle()

        assertEquals(listOf("u1"), fakeSyncRepository.syncedUserIds)
        assertEquals(listOf("tx-99" to ConflictResolution.KEEP_LOCAL), fakeSyncRepository.resolvedConflicts)

        viewModel.onAction(DashboardAction.DismissSyncDetails)
        assertFalse(viewModel.uiState.value.showSyncDetailsSheet)
    }
}
