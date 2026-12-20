package com.example.smartfin_app.presentation.screens.transactions

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.presentation.screens.dashboard.DashboardScreen
import com.example.smartfin_app.presentation.screens.dashboard.DashboardUiState
import com.example.smartfin_app.presentation.screens.transactions.details.TransactionDetailsContent
import com.example.smartfin_app.presentation.screens.transactions.details.TransactionDetailsUiState
import com.example.smartfin_app.presentation.screens.transactions.form.TransactionFormContent
import com.example.smartfin_app.presentation.screens.transactions.form.TransactionFormUiState
import com.example.smartfin_app.presentation.screens.transactions.history.TransactionDateGroup
import com.example.smartfin_app.presentation.screens.transactions.history.TransactionHistoryContent
import com.example.smartfin_app.presentation.screens.transactions.history.TransactionHistoryUiState
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionUiRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val salaryCategory = DefaultCategories.findById("inc_salary")!!
    private val foodCategory = DefaultCategories.findById("exp_food")!!
    private val today = LocalDate.of(2026, 12, 20)

    private val sampleItems = listOf(
        TransactionWithCategory(
            transaction = Transaction(
                id = "ui-tx-1",
                userId = "ui-test",
                type = TransactionType.INCOME,
                amountMinor = 185_000_00L,
                categoryId = salaryCategory.id,
                title = "Monthly Salary",
                description = "December payroll",
                paymentMethod = "Bank Transfer",
                transactionDate = today,
                createdAt = 2L,
                updatedAt = 2L
            ),
            category = salaryCategory
        ),
        TransactionWithCategory(
            transaction = Transaction(
                id = "ui-tx-2",
                userId = "ui-test",
                type = TransactionType.EXPENSE,
                amountMinor = 2_450_50L,
                categoryId = foodCategory.id,
                title = "Dinner at Harbour Court",
                description = "Team dinner",
                paymentMethod = "Card",
                transactionDate = today,
                createdAt = 1L,
                updatedAt = 1L
            ),
            category = foodCategory
        )
    )

    @Test
    fun dashboardWithRealFinancialState_rendersLightMode() {
        val state = DashboardUiState(
            greetingPrefix = "Good Evening,",
            selectedMonth = YearMonth.of(2026, 12),
            selectedMonthLabel = "Dec 2026",
            userDisplayName = "Kavindu",
            userEmail = "kavindu@smartfin.lk",
            financialSummary = FinancialSummary(
                totalBalanceMinor = 182_549_50L,
                totalIncomeMinor = 185_000_00L,
                totalExpenseMinor = 2_450_50L,
                monthlyIncomeMinor = 185_000_00L,
                monthlyExpenseMinor = 2_450_50L
            ),
            categoryExpenses = listOf(
                CategoryExpenseSummary(
                    category = foodCategory,
                    totalMinor = 2_450_50L,
                    transactionCount = 1
                )
            ),
            recentTransactions = sampleItems,
            isFinancialLoading = false
        )

        composeRule.setContent {
            SmartFinTheme(darkTheme = false) {
                DashboardScreen(
                    uiState = state,
                    onAction = {},
                    onOpenTransactions = {},
                    onOpenProfile = {}
                )
            }
        }

        composeRule.onNodeWithText("Rs. 182,549.50").assertIsDisplayed()
        composeRule.onNodeWithText("Through Dec 2026").assertIsDisplayed()
        saveScreenshot("phase05_dashboard_light.png")
    }

    @Test
    fun transactionHistory_rendersGroupedItemsInDarkMode() {
        val historyState = TransactionHistoryUiState(
            categories = DefaultCategories.all,
            transactions = sampleItems,
            groupedTransactions = listOf(
                TransactionDateGroup(
                    date = today,
                    label = "TODAY",
                    netMinor = 182_549_50L,
                    items = sampleItems
                )
            ),
            totalIncomeMinor = 185_000_00L,
            totalExpenseMinor = 2_450_50L,
            isLoading = false
        )

        composeRule.setContent {
            SmartFinTheme(darkTheme = true) {
                TransactionHistoryContent(
                    uiState = historyState,
                    onSearchQueryChange = {},
                    onTypeSelected = {},
                    onCategorySelected = {},
                    onDatePresetSelected = {},
                    onCustomDateRangeSelected = { _, _ -> },
                    onToggleSortOrder = {},
                    onClearFilters = {},
                    onOpenTransactionDetails = {},
                    onOpenAddIncome = {},
                    onOpenAddExpense = {},
                    onOpenScanReceipt = {},
                    onSelectBottomNavTab = {}
                )
            }
        }

        composeRule.onNodeWithText("Monthly Salary").assertIsDisplayed()
        composeRule.onNodeWithText("Dinner at Harbour Court").assertIsDisplayed()
        saveScreenshot("phase05_history_dark.png")
    }

    @Test
    fun addExpenseScreen_rendersFormAndScrollableReceiptSection() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = false) {
                TransactionFormContent(
                    uiState = TransactionFormUiState(
                        type = TransactionType.EXPENSE,
                        amountInput = "1250.50",
                        title = "Lunch at Cafe",
                        selectedCategoryId = "exp_food",
                        categories = DefaultCategories.byType(TransactionType.EXPENSE)
                    ),
                    onBack = {},
                    onAmountChange = {},
                    onTitleChange = {},
                    onCategorySelected = {},
                    onDateSelected = {},
                    onPaymentMethodSelected = {},
                    onDescriptionChange = {},
                    onOpenScanReceipt = {},
                    onSubmit = {}
                )
            }
        }

        composeRule.onNodeWithText("1250.50").assertIsDisplayed()
        composeRule.onNodeWithText("Save Expense").assertIsDisplayed()
        saveScreenshot("phase05_add_expense_light.png")
        composeRule.onNodeWithText("Attach receipt").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun transactionDetails_rendersDarkModeAndDeleteDialog() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = true) {
                TransactionDetailsContent(
                    uiState = TransactionDetailsUiState(
                        transactionId = sampleItems[1].transaction.id,
                        item = sampleItems[1],
                        isLoading = false,
                        showDeleteDialog = false
                    ),
                    onBack = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onDismissDeleteDialog = {},
                    onConfirmDelete = {}
                )
            }
        }

        composeRule.onNodeWithText("Dinner at Harbour Court").assertIsDisplayed()
        composeRule.onNodeWithText("Food & Dining").assertIsDisplayed()
        saveScreenshot("phase05_details_dark.png")
    }

    @Test
    fun transactionDetails_showsDeleteConfirmationDialog() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = false) {
                TransactionDetailsContent(
                    uiState = TransactionDetailsUiState(
                        transactionId = sampleItems[1].transaction.id,
                        item = sampleItems[1],
                        isLoading = false,
                        showDeleteDialog = true
                    ),
                    onBack = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onDismissDeleteDialog = {},
                    onConfirmDelete = {}
                )
            }
        }

        composeRule.onNodeWithText("Delete transaction?").assertIsDisplayed()
    }

    private fun saveScreenshot(fileName: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = context.externalCacheDir ?: context.cacheDir
        dir?.mkdirs()
        val outFile = File(dir ?: return, fileName)
        val bitmap = composeRule.onAllNodes(isRoot()).onFirst().captureToImage().asAndroidBitmap()
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
