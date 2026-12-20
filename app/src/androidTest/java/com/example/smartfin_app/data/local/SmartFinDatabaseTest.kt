package com.example.smartfin_app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.entity.TransactionEntity
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.data.repository.CategoryRepositoryImpl
import com.example.smartfin_app.data.repository.TransactionRepositoryImpl
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.SyncScheduler
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmartFinDatabaseTest {

    private lateinit var database: SmartFinDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var outboxDao: OutboxDao
    private lateinit var categoryRepository: CategoryRepositoryImpl
    private lateinit var transactionRepository: TransactionRepositoryImpl
    private val scheduledUsers = mutableListOf<String>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SmartFinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryDao = database.categoryDao()
        transactionDao = database.transactionDao()
        outboxDao = database.outboxDao()
        categoryRepository = CategoryRepositoryImpl(categoryDao)
        transactionRepository = TransactionRepositoryImpl(
            database = database,
            transactionDao = transactionDao,
            categoryDao = categoryDao,
            outboxDao = outboxDao,
            receiptAttachmentDao = database.receiptAttachmentDao(),
            receiptFileDataSource = ReceiptFileDataSource(context),
            syncScheduler = object : SyncScheduler {
                override fun scheduleUserSync(userId: String) {
                    scheduledUsers += userId
                }

                override fun cancelUserSync(userId: String) = Unit
            }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedDefaultCategories_isIdempotentAcrossRepeatedCalls() = runTest {
        categoryRepository.seedDefaultCategories()
        categoryRepository.seedDefaultCategories()

        assertEquals(DefaultCategories.all.size, categoryDao.count())
        val incomeCategories = categoryRepository.observeCategories(TransactionType.INCOME).first()
        val expenseCategories = categoryRepository.observeCategories(TransactionType.EXPENSE).first()
        assertEquals(6, incomeCategories.size)
        assertEquals(10, expenseCategories.size)
        assertNotNull(categoryDao.getById("inc_salary"))
        assertNotNull(categoryDao.getById("exp_food"))
    }

    @Test
    fun transactionCrudSearchFiltersAndCalculations_workInMinorUnits() = runTest {
        categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))

        val novSalary = TransactionEntity(
            id = "tx-nov-salary",
            userId = "user-a",
            type = TransactionType.INCOME,
            amountMinor = 150_000_00L,
            categoryId = "inc_salary",
            title = "November Salary",
            description = "Monthly 100% base pay",
            paymentMethod = "Bank Transfer",
            transactionDate = LocalDate.of(2026, 11, 28),
            createdAt = 100L,
            updatedAt = 100L
        )
        val decGroceries = TransactionEntity(
            id = "tx-dec-groceries",
            userId = "user-a",
            type = TransactionType.EXPENSE,
            amountMinor = 4_250_50L,
            categoryId = "exp_groceries",
            title = "Keells Groceries",
            description = "Weekly food items",
            paymentMethod = "Card",
            transactionDate = LocalDate.of(2026, 12, 10),
            createdAt = 200L,
            updatedAt = 200L
        )
        val decCafe = TransactionEntity(
            id = "tx-dec-food",
            userId = "user-a",
            type = TransactionType.EXPENSE,
            amountMinor = 1_200_00L,
            categoryId = "exp_food",
            title = "Cafe Lunch",
            description = "50% discount voucher",
            paymentMethod = "Cash",
            transactionDate = LocalDate.of(2026, 12, 15),
            createdAt = 300L,
            updatedAt = 300L
        )
        val janBonus = TransactionEntity(
            id = "tx-jan-bonus",
            userId = "user-a",
            type = TransactionType.INCOME,
            amountMinor = 50_000_00L,
            categoryId = "inc_business",
            title = "January Consulting",
            description = null,
            paymentMethod = "Bank Transfer",
            transactionDate = LocalDate.of(2027, 1, 5),
            createdAt = 400L,
            updatedAt = 400L
        )

        transactionDao.insert(novSalary)
        transactionDao.insert(decGroceries)
        transactionDao.insert(decCafe)
        transactionDao.insert(janBonus)

        // Verify literal "%" search escaping in SQL LIKE
        val percentMatches = transactionRepository.observeTransactions(
            userId = "user-a",
            filter = TransactionFilter(searchQuery = "50%")
        ).first()
        assertEquals(listOf("tx-dec-food"), percentMatches.map { it.id })

        // Verify date range + type + category filters
        val decExpenses = transactionRepository.observeTransactions(
            userId = "user-a",
            filter = TransactionFilter(
                type = TransactionType.EXPENSE,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 31)
            )
        ).first()
        assertEquals(listOf("tx-dec-food", "tx-dec-groceries"), decExpenses.map { it.id })

        // Verify summary through Dec 2026 excludes Jan 2027 income
        val decSummary = transactionRepository.observeFinancialSummary(
            userId = "user-a",
            month = YearMonth.of(2026, 12)
        ).first()
        assertEquals(150_000_00L, decSummary.totalIncomeMinor)
        assertEquals(5_450_50L, decSummary.totalExpenseMinor)
        assertEquals(144_549_50L, decSummary.totalBalanceMinor)
        assertEquals(0L, decSummary.monthlyIncomeMinor)
        assertEquals(5_450_50L, decSummary.monthlyExpenseMinor)

        // Verify category totals for Dec 2026
        val decCategories = transactionRepository.observeCategoryExpenses(
            userId = "user-a",
            month = YearMonth.of(2026, 12)
        ).first()
        assertEquals(2, decCategories.size)
        assertEquals("exp_groceries", decCategories.first().category.id)
        assertEquals(4_250_50L, decCategories.first().totalMinor)

        // Verify update preserves row and updates updatedAt
        val updateCount = transactionDao.updateForUser(
            id = "tx-dec-food",
            userId = "user-a",
            type = TransactionType.EXPENSE,
            amountMinor = 1_500_00L,
            categoryId = "exp_food",
            title = "Updated Cafe Lunch",
            description = "Updated note",
            paymentMethod = "Card",
            transactionDate = LocalDate.of(2026, 12, 15),
            updatedAt = 999L,
            localVersion = 2L,
            syncStatus = SyncStatus.PENDING
        )
        assertEquals(1, updateCount)
        val reloaded = transactionDao.getByIdForUser("user-a", "tx-dec-food")
        assertEquals("Updated Cafe Lunch", reloaded?.title)
        assertEquals(1_500_00L, reloaded?.amountMinor)
        assertEquals(999L, reloaded?.updatedAt)

        // Verify delete removes only target record
        val deleteCount = transactionDao.deleteForUser("user-a", "tx-dec-food")
        assertEquals(1, deleteCount)
        assertNull(transactionDao.getByIdForUser("user-a", "tx-dec-food"))
    }

    @Test
    fun userDataIsolation_preventsCrossUserReadsUpdatesAndDeletes() = runTest {
        categoryDao.insertAllIgnore(DefaultCategories.all.map(CategoryMapper::toEntity))

        transactionDao.insert(
            TransactionEntity(
                id = "tx-a-only",
                userId = "user-a",
                type = TransactionType.EXPENSE,
                amountMinor = 750_00L,
                categoryId = "exp_transport",
                title = "User A TukTuk",
                description = null,
                paymentMethod = "Cash",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        transactionDao.insert(
            TransactionEntity(
                id = "tx-b-only",
                userId = "user-b",
                type = TransactionType.INCOME,
                amountMinor = 25_000_00L,
                categoryId = "inc_freelance",
                title = "User B Project",
                description = null,
                paymentMethod = "Bank Transfer",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 2L,
                updatedAt = 2L
            )
        )

        val aTransactions = transactionRepository.observeTransactions("user-a", TransactionFilter()).first()
        assertEquals(listOf("tx-a-only"), aTransactions.map { it.id })
        assertNull(transactionRepository.getTransactionById("user-a", "tx-b-only"))

        val crossUserUpdate = transactionRepository.updateTransaction(
            transactionRepository.getTransactionById("user-b", "tx-b-only")!!.copy(userId = "user-a")
        )
        assertTrue(crossUserUpdate.isFailure)

        val crossUserDelete = transactionRepository.deleteTransaction("user-a", "tx-b-only")
        assertTrue(crossUserDelete.isFailure)

        // User B record stays intact
        assertNotNull(transactionRepository.getTransactionById("user-b", "tx-b-only"))
    }

    @Test
    fun atomicCreateUpdateAndSoftDelete_maintainOutboxAndExcludeTombstonesFromTotals() = runTest {
        val tx = Transaction(
            id = "tx-atomic",
            userId = "user-a",
            type = TransactionType.EXPENSE,
            amountMinor = 3_000_00L,
            categoryId = "exp_food",
            title = "Lunch",
            description = null,
            paymentMethod = "Cash",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = 10L,
            updatedAt = 10L
        )
        assertTrue(transactionRepository.addTransaction(tx).isSuccess)
        assertEquals(1, outboxDao.countForUser("user-a"))

        assertTrue(transactionRepository.updateTransaction(tx.copy(amountMinor = 4_500_00L, updatedAt = 20L)).isSuccess)
        val updatedEntity = transactionDao.getByIdForUser("user-a", "tx-atomic")
        assertEquals(2L, updatedEntity?.localVersion)
        assertEquals(1, outboxDao.countForUser("user-a"))

        assertTrue(transactionRepository.deleteTransaction("user-a", "tx-atomic").isSuccess)
        assertNull(transactionDao.getByIdForUser("user-a", "tx-atomic"))
        val tombstone = transactionDao.getByIdIncludingDeletedForUser("user-a", "tx-atomic")
        assertTrue(tombstone?.isDeleted == true)

        val decSummary = transactionRepository.observeFinancialSummary("user-a", YearMonth.of(2026, 12)).first()
        assertEquals(0L, decSummary.totalBalanceMinor)
        assertEquals(0L, decSummary.monthlyExpenseMinor)
    }
}
