package com.example.smartfin_app.presentation.screens.transactions.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.presentation.components.DateRangePreset
import com.example.smartfin_app.presentation.components.SmartFinBottomNavTab
import com.example.smartfin_app.presentation.components.SmartFinBottomNavigation
import com.example.smartfin_app.presentation.components.SmartFinEmptyState
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.components.TransactionFilterBar
import com.example.smartfin_app.presentation.components.TransactionListItem
import com.example.smartfin_app.presentation.components.TransactionSummaryCard
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers
import java.time.LocalDate

@Composable
fun TransactionHistoryScreen(
    onOpenTransactionDetails: (String) -> Unit,
    onOpenAddIncome: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    onSelectBottomNavTab: (SmartFinBottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionHistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TransactionHistoryContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onTypeSelected = viewModel::onTypeSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onDatePresetSelected = viewModel::onDatePresetSelected,
        onCustomDateRangeSelected = viewModel::onCustomDateRangeSelected,
        onToggleSortOrder = viewModel::toggleSortOrder,
        onClearFilters = viewModel::clearFilters,
        onOpenTransactionDetails = onOpenTransactionDetails,
        onOpenAddIncome = onOpenAddIncome,
        onOpenAddExpense = onOpenAddExpense,
        onOpenScanReceipt = onOpenScanReceipt,
        onSelectBottomNavTab = onSelectBottomNavTab,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryContent(
    uiState: TransactionHistoryUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeSelected: (TransactionType?) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onDatePresetSelected: (DateRangePreset) -> Unit,
    onCustomDateRangeSelected: (LocalDate, LocalDate) -> Unit,
    onToggleSortOrder: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenTransactionDetails: (String) -> Unit,
    onOpenAddIncome: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    onSelectBottomNavTab: (SmartFinBottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SmartFinDimens.spacingMd,
                        end = SmartFinDimens.spacingMd,
                        bottom = SmartFinDimens.spacingLg
                    ),
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                Text(
                    text = "Add Transaction",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Record a new LKR income or expense in your local ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.secondaryText
                )

                AddTransactionSheetRow(
                    title = "Add Expense",
                    subtitle = "Track purchases, bills, transport, and daily spending",
                    icon = Icons.Outlined.ArrowUpward,
                    iconBackground = extendedColors.expenseContainer,
                    iconTint = extendedColors.expenseText,
                    onClick = {
                        showAddSheet = false
                        onOpenAddExpense()
                    }
                )
                AddTransactionSheetRow(
                    title = "Add Income",
                    subtitle = "Record salary, freelance payments, or other earnings",
                    icon = Icons.Outlined.ArrowDownward,
                    iconBackground = extendedColors.incomeContainer,
                    iconTint = extendedColors.incomeText,
                    onClick = {
                        showAddSheet = false
                        onOpenAddIncome()
                    }
                )
                AddTransactionSheetRow(
                    title = "Scan Receipt",
                    subtitle = "Receipt OCR scanner (coming in a later phase)",
                    icon = Icons.Outlined.DocumentScanner,
                    iconBackground = extendedColors.primarySoft,
                    iconTint = extendedColors.accent,
                    onClick = {
                        showAddSheet = false
                        onOpenScanReceipt()
                    }
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = "Transactions",
                actions = {
                    val sortDescription = if (uiState.sortOrder == TransactionSortOrder.NEWEST_FIRST) {
                        "Sorted newest first. Tap to sort oldest first."
                    } else {
                        "Sorted oldest first. Tap to sort newest first."
                    }
                    Surface(
                        shape = CircleShape,
                        color = extendedColors.surfaceAlt,
                        border = BorderStroke(1.dp, extendedColors.border),
                        modifier = Modifier
                            .padding(end = SmartFinDimens.spacingSm)
                            .defaultMinSize(
                                minWidth = SmartFinDimens.minTouchTarget,
                                minHeight = SmartFinDimens.minTouchTarget
                            )
                            .clip(CircleShape)
                            .clickable(onClick = onToggleSortOrder)
                            .semantics { contentDescription = sortDescription }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            SmartFinBottomNavigation(
                selectedTab = SmartFinBottomNavTab.Transactions,
                onTabSelected = onSelectBottomNavTab
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                shape = RoundedCornerShape(SmartFinDimens.cardRadius),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add transaction"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = SmartFinDimens.spacingMd,
                end = SmartFinDimens.spacingMd,
                top = SmartFinDimens.spacingSm,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
        ) {
            item(key = "filter_bar", contentType = "filters") {
                TransactionFilterBar(
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    selectedType = uiState.selectedType,
                    onTypeSelected = onTypeSelected,
                    selectedCategoryId = uiState.selectedCategoryId,
                    onCategorySelected = onCategorySelected,
                    categories = uiState.categories,
                    dateRangePreset = uiState.dateRangePreset,
                    customStartDate = uiState.customStartDate,
                    customEndDate = uiState.customEndDate,
                    onDatePresetSelected = onDatePresetSelected,
                    onCustomDateRangeSelected = onCustomDateRangeSelected
                )
            }

            item(key = "summary_card", contentType = "summary") {
                TransactionSummaryCard(
                    incomeMinor = uiState.totalIncomeMinor,
                    expenseMinor = uiState.totalExpenseMinor
                )
            }

            if (uiState.hasActiveFilters) {
                item(key = "clear_filters_row", contentType = "filter_meta") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.transactions.size} matching transaction(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.secondaryText
                        )
                        TextButton(onClick = onClearFilters) {
                            Text(
                                text = "Clear filters",
                                style = MaterialTheme.typography.labelLarge,
                                color = extendedColors.accent
                            )
                        }
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    item(key = "loading_state", contentType = "loading") {
                        SmartFinLoadingIndicator(
                            message = "Loading transactions...",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = SmartFinDimens.spacingXl)
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    item(key = "error_state", contentType = "error") {
                        SmartFinErrorState(
                            title = "Unable to load transactions",
                            message = uiState.errorMessage,
                            actionLabel = "Reset filters",
                            onActionClick = onClearFilters
                        )
                    }
                }

                uiState.groupedTransactions.isEmpty() -> {
                    item(key = "empty_state", contentType = "empty") {
                        if (uiState.hasActiveFilters) {
                            SmartFinEmptyState(
                                title = "No matching transactions",
                                message = "No transactions match your current search or filter selection.",
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                actionLabel = "Clear filters",
                                onActionClick = onClearFilters
                            )
                        } else {
                            SmartFinEmptyState(
                                title = "No transactions recorded yet",
                                message = "Add your first income or expense in LKR to build your transaction history.",
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                actionLabel = "Add Transaction",
                                onActionClick = { showAddSheet = true }
                            )
                        }
                    }
                }

                else -> {
                    uiState.groupedTransactions.forEach { group ->
                        item(
                            key = "header_${group.date}",
                            contentType = "date_header"
                        ) {
                            DateGroupHeader(group = group)
                        }
                        items(
                            items = group.items,
                            key = { it.transaction.id },
                            contentType = { "transaction_item" }
                        ) { item ->
                            TransactionListItem(
                                item = item,
                                onClick = { onOpenTransactionDetails(item.transaction.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateGroupHeader(group: TransactionDateGroup) {
    val extendedColors = SmartFinTheme.extendedColors
    val netColor = when {
        group.netMinor > 0L -> extendedColors.incomeText
        group.netMinor < 0L -> extendedColors.expenseText
        else -> extendedColors.secondaryText
    }
    val netLabel = when {
        group.netMinor > 0L -> CurrencyUtils.formatSignedMinorLkr(group.netMinor, isIncome = true)
        group.netMinor < 0L -> CurrencyUtils.formatSignedMinorLkr(-group.netMinor, isIncome = false)
        else -> CurrencyUtils.formatMinorLkr(0L)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SmartFinDimens.spacingXs, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = group.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            ),
            color = extendedColors.secondaryText
        )
        Text(
            text = netLabel,
            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
            color = netColor
        )
    }
}

@Composable
private fun AddTransactionSheetRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    val extendedColors = SmartFinTheme.extendedColors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmartFinShapeTokens.Card)
            .clickable(onClick = onClick),
        shape = SmartFinShapeTokens.Card,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SmartFinDimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.secondaryText
                )
            }
        }
    }
}

private fun sampleHistoryUiState(): TransactionHistoryUiState {
    val today = LocalDate.of(2026, 12, 20)
    val salaryCategory = DefaultCategories.findById("inc_salary")!!
    val foodCategory = DefaultCategories.findById("exp_food")!!
    val items = listOf(
        TransactionWithCategory(
            transaction = Transaction(
                id = "sample-1",
                userId = "preview",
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
                id = "sample-2",
                userId = "preview",
                type = TransactionType.EXPENSE,
                amountMinor = 1_450_00L,
                categoryId = foodCategory.id,
                title = "Lunch at Cafe",
                description = null,
                paymentMethod = "Card",
                transactionDate = today,
                createdAt = 1L,
                updatedAt = 1L
            ),
            category = foodCategory
        )
    )
    return TransactionHistoryUiState(
        categories = DefaultCategories.all,
        transactions = items,
        groupedTransactions = listOf(
            TransactionDateGroup(
                date = today,
                label = "TODAY",
                netMinor = 183_550_00L,
                items = items
            )
        ),
        totalIncomeMinor = 185_000_00L,
        totalExpenseMinor = 1_450_00L,
        isLoading = false
    )
}

@Preview(showBackground = true)
@Composable
private fun TransactionHistoryLightPreview() {
    SmartFinTheme(darkTheme = false) {
        TransactionHistoryContent(
            uiState = sampleHistoryUiState(),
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

@Preview(showBackground = true)
@Composable
private fun TransactionHistoryDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        TransactionHistoryContent(
            uiState = sampleHistoryUiState(),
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
