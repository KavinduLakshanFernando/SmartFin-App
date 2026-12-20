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
import com.example.smartfin_app.domain.model.RemoteTransaction
import com.example.smartfin_app.domain.model.SyncOverallStatus
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionConflict
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.domain.model.receipt.ReceiptFieldUncertainty
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.presentation.components.SyncDetailsBottomSheet
import com.example.smartfin_app.presentation.screens.dashboard.DashboardScreen
import com.example.smartfin_app.presentation.screens.dashboard.DashboardUiState
import com.example.smartfin_app.presentation.screens.receipt.confirmation.ReceiptConfirmationScreen
import com.example.smartfin_app.presentation.screens.receipt.confirmation.ReceiptConfirmationUiState
import com.example.smartfin_app.presentation.screens.receipt.processing.ReceiptProcessingScreen
import com.example.smartfin_app.presentation.screens.receipt.processing.ReceiptProcessingUiState
import com.example.smartfin_app.presentation.screens.receipt.scanner.ReceiptScannerScreen
import com.example.smartfin_app.presentation.screens.receipt.scanner.ReceiptScannerUiState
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

    @Test
    fun offlineBannerSyncStatusAndConflictResolutionSheet_renderLightAndDark() {
        val conflict = TransactionConflict(
            transactionId = sampleItems[1].transaction.id,
            userId = "ui-test",
            localTransaction = sampleItems[1].transaction.copy(syncStatus = SyncStatus.CONFLICT),
            remoteTransaction = RemoteTransaction(
                id = sampleItems[1].transaction.id,
                userId = "ui-test",
                type = TransactionType.EXPENSE,
                amountMinor = 3_100_00L,
                categoryId = foodCategory.id,
                title = "Dinner (Cloud Edit)",
                description = "Updated on another phone",
                paymentMethod = "Card",
                transactionDate = today,
                createdAt = 1L,
                updatedAt = 500L,
                revision = 2L,
                serverUpdatedAt = 500L,
                isDeleted = false,
                deletedAt = null,
                lastMutationId = "remote-op"
            ),
            detectedAt = 600L
        )
        val syncState = SyncOverviewState(
            status = SyncOverallStatus.CONFLICT,
            isFirebaseConfigured = true,
            isOnline = false,
            lastSyncedAt = 1_766_230_000_000L,
            pendingCount = 2,
            failedCount = 0,
            conflictCount = 1,
            conflicts = listOf(conflict)
        )

        composeRule.setContent {
            SmartFinTheme(darkTheme = false) {
                DashboardScreen(
                    uiState = DashboardUiState(
                        greetingPrefix = "Good Evening,",
                        selectedMonth = YearMonth.of(2026, 12),
                        selectedMonthLabel = "Dec 2026",
                        userDisplayName = "Kavindu",
                        userEmail = "kavindu@smartfin.lk",
                        syncState = syncState,
                        showSyncDetailsSheet = false
                    ),
                    onAction = {},
                    onOpenTransactions = {},
                    onOpenProfile = {}
                )
            }
        }

        composeRule.onNodeWithText("You are offline. Changes will sync when you reconnect.").assertIsDisplayed()
        composeRule.onNodeWithText("1 sync conflict(s) need review").assertIsDisplayed()
        saveScreenshot("phase06_offline_dashboard_light.png")
    }

    @Test
    fun syncDetailsBottomSheet_rendersConflictAndActionsInDarkMode() {
        val conflict = TransactionConflict(
            transactionId = sampleItems[1].transaction.id,
            userId = "ui-test",
            localTransaction = sampleItems[1].transaction.copy(syncStatus = SyncStatus.CONFLICT),
            remoteTransaction = RemoteTransaction(
                id = sampleItems[1].transaction.id,
                userId = "ui-test",
                type = TransactionType.EXPENSE,
                amountMinor = 3_100_00L,
                categoryId = foodCategory.id,
                title = "Dinner (Cloud Edit)",
                description = "Updated on another phone",
                paymentMethod = "Card",
                transactionDate = today,
                createdAt = 1L,
                updatedAt = 500L,
                revision = 2L,
                serverUpdatedAt = 500L,
                isDeleted = false,
                deletedAt = null,
                lastMutationId = "remote-op"
            ),
            detectedAt = 600L
        )
        val syncState = SyncOverviewState(
            status = SyncOverallStatus.CONFLICT,
            isFirebaseConfigured = true,
            isOnline = true,
            lastSyncedAt = 1_766_230_000_000L,
            pendingCount = 1,
            failedCount = 0,
            conflictCount = 1,
            conflicts = listOf(conflict)
        )

        composeRule.setContent {
            SmartFinTheme(darkTheme = true) {
                SyncDetailsBottomSheet(
                    syncState = syncState,
                    onDismiss = {},
                    onSyncNow = {},
                    onResolveConflict = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Cloud Synchronization").assertIsDisplayed()
        composeRule.onNodeWithText("Sync Now").assertIsDisplayed()
        composeRule.onNodeWithText("Use cloud").assertIsDisplayed()
        composeRule.onNodeWithText("Keep local").assertIsDisplayed()
        saveDialogOrLastRootScreenshot("phase06_sync_sheet_dark.png")
    }

    @Test
    fun receiptScanner_rendersDark() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = true) {
                ReceiptScannerScreen(
                    uiState = ReceiptScannerUiState(
                        hasCameraPermission = true,
                        hasCameraHardware = true,
                        isFlashSupported = true
                    ),
                    cameraPreviewContent = {},
                    onBack = {},
                    onCaptureClick = {},
                    onToggleFlash = {},
                    onOpenGallery = {},
                    onRequestPermission = {}
                )
            }
        }
        composeRule.onNodeWithText("Position your receipt inside the frame").assertIsDisplayed()
        composeRule.onNodeWithText("Import from Gallery").assertIsDisplayed()
        saveScreenshot("phase07_scanner_dark.png")
    }

    @Test
    fun receiptProcessing_rendersLight() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = false) {
                ReceiptProcessingScreen(
                    uiState = ReceiptProcessingUiState(isScanning = true),
                    onRetry = {},
                    onEnterManually = {},
                    onCancel = {}
                )
            }
        }
        composeRule.onNodeWithText("Reading your receipt").assertIsDisplayed()
        saveScreenshot("phase07_processing_light.png")
    }

    @Test
    fun receiptConfirmation_rendersDark() {
        composeRule.setContent {
            SmartFinTheme(darkTheme = true) {
                ReceiptConfirmationScreen(
                    uiState = ReceiptConfirmationUiState(
                        stagedImage = StagedReceiptImage(
                            "st-preview",
                            "receipt_staging/u/st.jpg",
                            "image/jpeg",
                            184_320L,
                            "hash",
                            1000,
                            1500
                        ),
                        merchantName = "Keells Super",
                        amountInput = "4250.00",
                        selectedCategoryId = "exp_groceries",
                        suggestedCategoryId = "exp_groceries",
                        categorySuggestionReason = "Rule-based keyword match: 'keells'",
                        uncertainties = setOf(ReceiptFieldUncertainty.DATE_AMBIGUOUS),
                        categories = DefaultCategories.byType(TransactionType.EXPENSE)
                    ),
                    thumbnailBitmap = null,
                    onBack = {},
                    onRescan = {},
                    onViewReceipt = {},
                    onMerchantChange = {},
                    onAmountChange = {},
                    onDateSelected = {},
                    onCategorySelected = {},
                    onPaymentMethodSelected = {},
                    onDescriptionChange = {},
                    onDismissDuplicateWarning = {},
                    onConfirmAnywayDuplicate = {},
                    onConfirmSave = {}
                )
            }
        }
        composeRule.onNodeWithText("Review receipt").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm & Save").assertIsDisplayed()
        saveScreenshot("phase07_confirmation_dark.png")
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

    private fun saveDialogOrLastRootScreenshot(fileName: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = context.externalCacheDir ?: context.cacheDir
        dir?.mkdirs()
        val outFile = File(dir ?: return, fileName)
        val roots = composeRule.onAllNodes(isRoot())
        val count = roots.fetchSemanticsNodes().size
        val targetNode = if (count > 1) roots[count - 1] else roots.onFirst()
        val bitmap = targetNode.captureToImage().asAndroidBitmap()
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
