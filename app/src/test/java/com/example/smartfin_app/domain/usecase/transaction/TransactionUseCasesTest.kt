package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.testutil.FakeAuthRepository
import com.example.smartfin_app.testutil.FakeCategoryRepository
import com.example.smartfin_app.testutil.FakeTransactionRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionUseCasesTest {

    private val authRepository = FakeAuthRepository()
    private val categoryRepository = FakeCategoryRepository()
    private val transactionRepository = FakeTransactionRepository()

    private val addUseCase = AddTransactionUseCase(authRepository, categoryRepository, transactionRepository)
    private val updateUseCase = UpdateTransactionUseCase(authRepository, categoryRepository, transactionRepository)
    private val deleteUseCase = DeleteTransactionUseCase(authRepository, transactionRepository)
    private val getByIdUseCase = GetTransactionByIdUseCase(authRepository, categoryRepository, transactionRepository)
    private val observeTransactionsUseCase = ObserveTransactionsUseCase(authRepository, categoryRepository, transactionRepository)
    private val observeSummaryUseCase = ObserveFinancialSummaryUseCase(authRepository, transactionRepository)
    private val observeCategoryExpensesUseCase = ObserveCategoryExpensesUseCase(authRepository, categoryRepository, transactionRepository)
    private val observeRecentUseCase = ObserveRecentTransactionsUseCase(authRepository, categoryRepository, transactionRepository)

    private val userA = AuthUser("user-a", "a@smartfin.lk", "User A", isEmailVerified = true)
    private val userB = AuthUser("user-b", "b@smartfin.lk", "User B", isEmailVerified = true)
    private val unverifiedUser = AuthUser("user-u", "u@smartfin.lk", "Unverified", isEmailVerified = false)

    @Test
    fun addUpdateDelete_enforcesVerifiedUserValidationAndTypeMatch() = runTest {
        authRepository.setCurrentUser(unverifiedUser)
        val unverifiedResult = addUseCase(
            type = TransactionType.EXPENSE,
            title = "Coffee",
            amountInput = "450.00",
            categoryId = "exp_food",
            transactionDate = LocalDate.of(2026, 12, 20),
            paymentMethod = "Cash",
            description = null
        )
        assertTrue(unverifiedResult.isFailure)

        authRepository.setCurrentUser(userA)
        val mismatchResult = addUseCase(
            type = TransactionType.INCOME,
            title = "Invalid category",
            amountInput = "1000.00",
            categoryId = "exp_food",
            transactionDate = LocalDate.of(2026, 12, 20),
            paymentMethod = "Cash",
            description = null
        )
        assertTrue(mismatchResult.isFailure)

        val added = addUseCase(
            type = TransactionType.EXPENSE,
            title = "Lunch",
            amountInput = "1250.50",
            categoryId = "exp_food",
            transactionDate = LocalDate.of(2026, 12, 20),
            paymentMethod = "Card",
            description = "Office canteen"
        ).getOrThrow()

        assertEquals(125050L, added.amountMinor)
        assertEquals("user-a", added.userId)
        assertEquals(1, transactionRepository.snapshot().size)

        val updated = updateUseCase(
            transactionId = added.id,
            type = TransactionType.EXPENSE,
            title = "Team Lunch",
            amountInput = "2500.00",
            categoryId = "exp_food",
            transactionDate = LocalDate.of(2026, 12, 20),
            paymentMethod = "Bank Transfer",
            description = "Updated note"
        ).getOrThrow()

        assertEquals(1, transactionRepository.snapshot().size)
        assertEquals("Team Lunch", updated.title)
        assertEquals(250000L, updated.amountMinor)

        assertTrue(deleteUseCase(added.id).isSuccess)
        assertTrue(transactionRepository.snapshot().isEmpty())
    }

    @Test
    fun financialSummary_distinguishesAccumulatedBalanceThroughMonthEndFromMonthlyCashFlow() = runTest {
        authRepository.setCurrentUser(userA)
        transactionRepository.seed(
            Transaction(
                id = "t1",
                userId = userA.uid,
                type = TransactionType.INCOME,
                amountMinor = 100_000_00L,
                categoryId = "inc_salary",
                title = "Nov Salary",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 11, 25),
                createdAt = 1L,
                updatedAt = 1L
            ),
            Transaction(
                id = "t2",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 25_000_00L,
                categoryId = "exp_rent",
                title = "Nov Rent",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 11, 28),
                createdAt = 2L,
                updatedAt = 2L
            ),
            Transaction(
                id = "t3",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 10_000_00L,
                categoryId = "exp_food",
                title = "Dec Groceries",
                description = null,
                paymentMethod = "Card",
                transactionDate = LocalDate.of(2026, 12, 10),
                createdAt = 3L,
                updatedAt = 3L
            ),
            Transaction(
                id = "t4",
                userId = userA.uid,
                type = TransactionType.INCOME,
                amountMinor = 50_000_00L,
                categoryId = "inc_freelance",
                title = "Jan Contract",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2027, 1, 5),
                createdAt = 4L,
                updatedAt = 4L
            )
        )

        val decSummary = observeSummaryUseCase(YearMonth.of(2026, 12)).first()
        assertEquals(65_000_00L, decSummary.totalBalanceMinor)
        assertEquals(100_000_00L, decSummary.totalIncomeMinor)
        assertEquals(35_000_00L, decSummary.totalExpenseMinor)
        assertEquals(0L, decSummary.monthlyIncomeMinor)
        assertEquals(10_000_00L, decSummary.monthlyExpenseMinor)

        val decCategories = observeCategoryExpensesUseCase(YearMonth.of(2026, 12)).first()
        assertEquals(1, decCategories.size)
        assertEquals("exp_food", decCategories.first().category.id)
        assertEquals(10_000_00L, decCategories.first().totalMinor)
    }

    @Test
    fun userDataIsolationAndAccountSwitching_neverLeaksAnotherUsersTransactions() = runTest {
        transactionRepository.seed(
            Transaction(
                id = "tx-a",
                userId = userA.uid,
                type = TransactionType.EXPENSE,
                amountMinor = 500_00L,
                categoryId = "exp_food",
                title = "User A Expense",
                description = null,
                paymentMethod = "Cash",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 1L,
                updatedAt = 1L
            ),
            Transaction(
                id = "tx-b",
                userId = userB.uid,
                type = TransactionType.INCOME,
                amountMinor = 9_000_00L,
                categoryId = "inc_salary",
                title = "User B Income",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 2L,
                updatedAt = 2L
            )
        )

        authRepository.setCurrentUser(userA)
        val aList = observeTransactionsUseCase(TransactionFilter()).first()
        assertEquals(listOf("tx-a"), aList.map { it.transaction.id })
        assertEquals(null, getByIdUseCase("tx-b"))
        assertTrue(deleteUseCase("tx-b").isFailure)

        authRepository.setCurrentUser(userB)
        val bRecent = observeRecentUseCase(limit = 5).first()
        assertEquals(listOf("tx-b"), bRecent.map { it.transaction.id })

        authRepository.setCurrentUser(null)
        assertTrue(observeTransactionsUseCase().first().isEmpty())
    }
}
