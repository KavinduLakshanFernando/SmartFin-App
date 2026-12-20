package com.example.smartfin_app.presentation.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.presentation.components.CategoryIconMapper
import com.example.smartfin_app.presentation.components.DashboardSyncStatusBar
import com.example.smartfin_app.presentation.components.OfflineSyncBanner
import com.example.smartfin_app.presentation.components.SmartFinAiInsightCard
import com.example.smartfin_app.presentation.components.SmartFinBalanceCard
import com.example.smartfin_app.presentation.components.SmartFinBottomNavTab
import com.example.smartfin_app.presentation.components.SmartFinBottomNavigation
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinConfirmDialog
import com.example.smartfin_app.presentation.components.SmartFinEmptyState
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinSavingsGoalCard
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.components.SmartFinSummaryTile
import com.example.smartfin_app.presentation.components.SmartFinTransactionCard
import com.example.smartfin_app.presentation.components.SyncDetailsBottomSheet
import com.example.smartfin_app.presentation.components.TransactionListItem
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.PrimaryBlueDark
import com.example.smartfin_app.presentation.theme.SecondaryBlue
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardRoute(
    onOpenTransactions: () -> Unit,
    onOpenTransactionDetails: (String) -> Unit,
    onOpenAddIncome: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAiInsights: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DashboardNavigationEvent.SignedOut -> onSignedOut()
            }
        }
    }

    DashboardScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onOpenTransactions = onOpenTransactions,
        onOpenTransactionDetails = onOpenTransactionDetails,
        onOpenAddIncome = onOpenAddIncome,
        onOpenAddExpense = onOpenAddExpense,
        onOpenScanReceipt = onOpenScanReceipt,
        onOpenBudgets = onOpenBudgets,
        onOpenSavingsGoals = onOpenSavingsGoals,
        onOpenAnalytics = onOpenAnalytics,
        onOpenAiInsights = onOpenAiInsights,
        onOpenNotifications = onOpenNotifications,
        onOpenProfile = onOpenProfile
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onAction: (DashboardAction) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTransactionDetails: (String) -> Unit = {},
    onOpenAddIncome: () -> Unit = {},
    onOpenAddExpense: () -> Unit = {},
    onOpenScanReceipt: () -> Unit = {},
    onOpenBudgets: () -> Unit = {},
    onOpenSavingsGoals: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenAiInsights: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val displayName = uiState.userDisplayName
        .ifBlank { uiState.userEmail.substringBefore('@') }
        .ifBlank { "SmartFin User" }
    val avatarInitial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    val preview = uiState.previewSample

    if (uiState.showSignOutDialog) {
        SmartFinConfirmDialog(
            title = "Sign out of SmartFin?",
            body = "You will need your email and password to sign back in. Synced data stays on your account.",
            confirmLabel = "Sign out",
            onConfirm = { onAction(DashboardAction.SignOut) },
            onDismiss = { onAction(DashboardAction.DismissSignOutDialog) },
            isDestructive = true,
            confirmEnabled = !uiState.isSigningOut
        )
    }

    if (uiState.showSyncDetailsSheet) {
        SyncDetailsBottomSheet(
            syncState = uiState.syncState,
            onDismiss = { onAction(DashboardAction.DismissSyncDetails) },
            onSyncNow = { onAction(DashboardAction.SyncNow) },
            onResolveConflict = { txId, resolution ->
                onAction(DashboardAction.ResolveConflict(txId, resolution))
            }
        )
    }

    SmartFinScreenContainer(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            DashboardHeader(
                avatarInitial = avatarInitial,
                greetingPrefix = uiState.greetingPrefix,
                displayName = displayName,
                selectedMonth = uiState.selectedMonth,
                monthLabel = uiState.selectedMonthLabel,
                onSelectMonth = { month -> onAction(DashboardAction.SelectMonth(month)) },
                onAvatarClick = onOpenProfile,
                onNotificationsClick = onOpenNotifications,
                showNotificationDot = preview != null
            )
        },
        bottomBar = {
            SmartFinBottomNavigation(
                selectedTab = SmartFinBottomNavTab.Home,
                onTabSelected = { tab ->
                    when (tab) {
                        SmartFinBottomNavTab.Home -> Unit
                        SmartFinBottomNavTab.Transactions -> onOpenTransactions()
                        SmartFinBottomNavTab.Scan -> onOpenScanReceipt()
                        SmartFinBottomNavTab.Analytics -> onOpenAnalytics()
                        SmartFinBottomNavTab.Profile -> onOpenProfile()
                    }
                }
            )
        },
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = SmartFinDimens.spacingMd,
                    end = SmartFinDimens.spacingMd,
                    top = SmartFinDimens.spacingXs,
                    bottom = SmartFinDimens.spacingLg
                ),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
        ) {
            if (preview == null) {
                if (uiState.syncState.isFirebaseConfigured && !uiState.syncState.isOnline) {
                    OfflineSyncBanner(
                        onRetryClick = { onAction(DashboardAction.SyncNow) },
                        isRetryEnabled = !uiState.syncState.isManualSyncInProgress
                    )
                }
                DashboardSyncStatusBar(
                    syncState = uiState.syncState,
                    onClick = { onAction(DashboardAction.OpenSyncDetails) }
                )
            }

            val summary = uiState.financialSummary
            val realBalanceText = if (summary.totalBalanceMinor < 0L) {
                CurrencyUtils.formatSignedMinorLkr(-summary.totalBalanceMinor, isIncome = false)
            } else {
                CurrencyUtils.formatMinorLkr(summary.totalBalanceMinor)
            }
            val realBalanceMeta = when {
                summary.totalIncomeMinor == 0L && summary.totalExpenseMinor == 0L -> "No entries yet"
                summary.totalIncomeMinor > 0L -> {
                    val retainedPct = (((summary.totalIncomeMinor - summary.totalExpenseMinor).coerceAtLeast(0L) * 100L) / summary.totalIncomeMinor).toInt()
                    "$retainedPct% net retained"
                }
                else -> "Cumulative total"
            }

            SmartFinBalanceCard(
                balanceText = preview?.balanceAmount ?: realBalanceText,
                chipText = preview?.balanceChip ?: "Through ${uiState.selectedMonthLabel}",
                metaText = preview?.balanceMeta ?: realBalanceMeta,
                isBalanceVisible = uiState.isBalanceVisible,
                onToggleVisibility = { onAction(DashboardAction.ToggleBalanceVisibility) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                SmartFinSummaryTile(
                    label = "MONTHLY INCOME",
                    value = preview?.monthlyIncome ?: CurrencyUtils.formatMinorLkr(summary.monthlyIncomeMinor),
                    subtitle = if (preview == null) "Cash inflow · ${uiState.selectedMonthLabel}" else null,
                    icon = Icons.Outlined.ArrowDownward,
                    iconTint = extendedColors.incomeText,
                    iconBackground = extendedColors.incomeContainer,
                    valueColor = extendedColors.incomeText,
                    modifier = Modifier.weight(1f)
                )
                SmartFinSummaryTile(
                    label = "MONTHLY EXPENSES",
                    value = preview?.monthlyExpense ?: CurrencyUtils.formatMinorLkr(summary.monthlyExpenseMinor),
                    subtitle = if (preview == null) "Cash outflow · ${uiState.selectedMonthLabel}" else null,
                    icon = Icons.Outlined.ArrowUpward,
                    iconTint = extendedColors.expenseText,
                    iconBackground = extendedColors.expenseContainer,
                    valueColor = extendedColors.expenseText,
                    modifier = Modifier.weight(1f)
                )
            }

            SmartFinCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXxxs)
                ) {
                    QuickActionTile(
                        label = "Add Income",
                        icon = Icons.Outlined.Add,
                        iconTint = extendedColors.incomeText,
                        tileBackground = extendedColors.incomeContainer,
                        onClick = onOpenAddIncome,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Add Expense",
                        icon = Icons.Outlined.Remove,
                        iconTint = extendedColors.expenseText,
                        tileBackground = extendedColors.expenseContainer,
                        onClick = onOpenAddExpense,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Scan Receipt",
                        icon = Icons.Outlined.QrCodeScanner,
                        iconTint = extendedColors.accent,
                        tileBackground = extendedColors.primarySoft,
                        onClick = onOpenScanReceipt,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Set Budget",
                        icon = Icons.Outlined.PieChart,
                        iconTint = extendedColors.warningText,
                        tileBackground = extendedColors.warningContainer,
                        onClick = onOpenBudgets,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Authenticated session card preserving accessible Sign Out action
            SmartFinCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Signed in as",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.secondaryText
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.userEmail.ifBlank { "No email available" },
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (uiState.signOutError != null) {
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                    Text(
                        text = uiState.signOutError,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.expenseText
                    )
                }
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
                SmartFinOutlinedButton(
                    text = if (uiState.isSigningOut) "Signing Out…" else "Sign Out",
                    leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = { onAction(DashboardAction.RequestSignOut) },
                    enabled = !uiState.isSigningOut
                )
            }

            DashboardSectionHeader(
                title = "Spending overview",
                actionLabel = uiState.selectedMonthLabel,
                onActionClick = onOpenTransactions
            )

            if (preview != null) {
                PreviewSpendingCard(preview)
            } else if (uiState.categoryExpenses.isEmpty()) {
                SmartFinCard {
                    Text(
                        text = "No spending recorded in ${uiState.selectedMonthLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = "Record expenses for ${uiState.selectedMonthLabel} to see category totals and breakdown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.secondaryText
                    )
                }
            } else {
                RealSpendingOverviewCard(
                    monthLabel = uiState.selectedMonthLabel,
                    monthlyIncomeMinor = uiState.financialSummary.monthlyIncomeMinor,
                    monthlyExpenseMinor = uiState.financialSummary.monthlyExpenseMinor,
                    categoryExpenses = uiState.categoryExpenses
                )
            }

            DashboardSectionHeader(
                title = "Budgets",
                actionLabel = "View all",
                onActionClick = onOpenBudgets
            )

            if (preview != null) {
                PreviewBudgetsCard(onOpenBudgets)
            } else {
                SmartFinCard {
                    Text(
                        text = "No budgets configured yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = "Category limits and progress alerts will be enabled in a future phase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
                    SmartFinOutlinedButton(
                        text = "Open Budgets",
                        onClick = onOpenBudgets
                    )
                }
            }

            DashboardSectionHeader(
                title = "Savings goals",
                actionLabel = "View all",
                onActionClick = onOpenSavingsGoals
            )

            if (preview != null) {
                SmartFinSavingsGoalCard(
                    title = "Emergency Fund",
                    deadline = "Target · 31 Aug 2025",
                    progressFraction = 0.60f,
                    savedSummary = "LKR 18,000 of 30,000",
                    percentageLabel = "60% saved",
                    icon = Icons.Outlined.Savings,
                    onClick = onOpenSavingsGoals
                )
            } else {
                SmartFinCard {
                    Text(
                        text = "No savings goals yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = "Set target amounts and deadlines once savings tracking is enabled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
                    SmartFinOutlinedButton(
                        text = "Open Savings Goals",
                        onClick = onOpenSavingsGoals
                    )
                }
            }

            if (preview != null) {
                SmartFinAiInsightCard(
                    eyebrow = "AI INSIGHT",
                    meta = "Generated today",
                    body = "You spent LKR 1,240 less on transport than last month. Move that into your Emergency Fund and you will reach the target three weeks sooner.",
                    actionLabel = "View insights",
                    onActionClick = onOpenAiInsights
                )
            } else {
                SmartFinAiInsightCard(
                    eyebrow = "AI INSIGHT",
                    meta = "Coming soon",
                    body = "Personalized AI spending insights and next-month expense predictions will appear here once transaction history is available.",
                    actionLabel = "Open AI Insights",
                    onActionClick = onOpenAiInsights
                )
            }

            DashboardSectionHeader(
                title = "Recent transactions",
                actionLabel = "View all",
                onActionClick = onOpenTransactions
            )

            if (preview != null) {
                SmartFinTransactionCard(
                    merchant = "Keells Supermarket",
                    meta = "Groceries · Today, 6:24 PM",
                    amount = "− LKR 4,250.00",
                    amountMeta = "Cash payment",
                    icon = Icons.Outlined.ShoppingCart,
                    iconTint = extendedColors.expenseText,
                    iconBackground = extendedColors.expenseContainer,
                    amountColor = extendedColors.expenseText
                )
                SmartFinTransactionCard(
                    merchant = "Salary · WSO2",
                    meta = "Income · 25 Mar, 9:02 AM",
                    amount = "+ LKR 65,000.00",
                    amountMeta = "Employer deposit",
                    icon = Icons.Outlined.ArrowDownward,
                    iconTint = extendedColors.incomeText,
                    iconBackground = extendedColors.incomeContainer,
                    amountColor = extendedColors.incomeText
                )
                SmartFinTransactionCard(
                    merchant = "PickMe Ride",
                    meta = "Transport · 24 Mar, 8:12 AM",
                    amount = "− LKR 1,150.00",
                    amountMeta = "Cash payment",
                    icon = Icons.Outlined.LocalTaxi,
                    iconTint = extendedColors.accent,
                    iconBackground = extendedColors.primarySoft,
                    amountColor = extendedColors.expenseText
                )
            } else if (uiState.recentTransactions.isEmpty()) {
                SmartFinEmptyState(
                    title = "No transactions yet",
                    message = "Add your first LKR income or expense to start tracking your balance offline.",
                    actionLabel = "Add Expense",
                    onActionClick = onOpenAddExpense
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)) {
                    uiState.recentTransactions.forEach { item ->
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

@Composable
private fun DashboardHeader(
    avatarInitial: String,
    greetingPrefix: String,
    displayName: String,
    selectedMonth: YearMonth,
    monthLabel: String,
    onSelectMonth: (YearMonth) -> Unit,
    onAvatarClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    showNotificationDot: Boolean
) {
    val extendedColors = SmartFinTheme.extendedColors
    var showMonthMenu by rememberSaveable { mutableStateOf(false) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH) }
    val recentMonths = remember {
        val current = YearMonth.now()
        (0..11).map { offset -> current.minusMonths(offset.toLong()) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = SmartFinDimens.spacingMd, vertical = SmartFinDimens.spacingSm),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(
                    minWidth = SmartFinDimens.minTouchTarget,
                    minHeight = SmartFinDimens.minTouchTarget
                )
                .clip(SmartFinShapeTokens.Pill)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Open profile",
                    onClick = onAvatarClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(SmartFinShapeTokens.Pill)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(PrimaryBlueDark, SecondaryBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatarInitial,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnPrimaryWhite
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greetingPrefix,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp
                ),
                color = extendedColors.secondaryText
            )
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                    .clip(SmartFinShapeTokens.Pill)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Select month",
                        onClick = { showMonthMenu = true }
                    ),
                shape = SmartFinShapeTokens.Pill,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Change month",
                        tint = extendedColors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = showMonthMenu,
                onDismissRequest = { showMonthMenu = false }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SmartFinDimens.spacingXs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onSelectMonth(selectedMonth.minusMonths(1))
                            showMonthMenu = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous month"
                        )
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(
                        onClick = {
                            onSelectMonth(selectedMonth.plusMonths(1))
                            showMonthMenu = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Next month"
                        )
                    }
                }
                HorizontalDivider(color = extendedColors.border)
                recentMonths.forEach { month ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = month.format(monthFormatter),
                                fontWeight = if (month == selectedMonth) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                },
                                color = if (month == selectedMonth) {
                                    extendedColors.accent
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        },
                        onClick = {
                            onSelectMonth(month)
                            showMonthMenu = false
                        }
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(SmartFinDimens.minTouchTarget)
                .clip(SmartFinShapeTokens.Pill)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Notifications",
                    onClick = onNotificationsClick
                ),
            shape = SmartFinShapeTokens.Pill,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(SmartFinDimens.iconSizeMd)
                )
                if (showNotificationDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(8.dp)
                            .clip(SmartFinShapeTokens.Pill)
                            .background(extendedColors.expense)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    tileBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
            .clip(SmartFinShapeTokens.CategoryTile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(SmartFinShapeTokens.QuickActionTile)
                .background(tileBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(SmartFinDimens.iconSizeMd)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun DashboardSectionHeader(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val extendedColors = SmartFinTheme.extendedColors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = extendedColors.accent,
            modifier = Modifier
                .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                .clip(SmartFinShapeTokens.Pill)
                .clickable(role = Role.Button, onClick = onActionClick)
                .padding(horizontal = SmartFinDimens.spacingXs, vertical = SmartFinDimens.spacingSm)
        )
    }
}

@Composable
private fun RealSpendingOverviewCard(
    monthLabel: String,
    monthlyIncomeMinor: Long,
    monthlyExpenseMinor: Long,
    categoryExpenses: List<CategoryExpenseSummary>
) {
    val extendedColors = SmartFinTheme.extendedColors
    val safeExpenseTotal = categoryExpenses.sumOf { it.totalMinor }.coerceAtLeast(1L)
    val spendNote = if (monthlyIncomeMinor > 0L) {
        val percentOfIncome = ((monthlyExpenseMinor * 100L) / monthlyIncomeMinor).toInt()
        "Spent in $monthLabel · $percentOfIncome% of monthly income"
    } else {
        "Spent in $monthLabel across ${categoryExpenses.size} category(ies)"
    }

    SmartFinCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = CurrencyUtils.formatMinorLkr(monthlyExpenseMinor),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    letterSpacing = (-0.6).sp
                ).tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = spendNote,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp
                ),
                color = extendedColors.secondaryText
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SmartFinShapeTokens.Pill),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            categoryExpenses.take(5).forEach { entry ->
                val style = CategoryIconMapper.styleFor(entry.category)
                Box(
                    modifier = Modifier
                        .weight(entry.totalMinor.coerceAtLeast(1L).toFloat())
                        .height(8.dp)
                        .background(style.tint)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)) {
            categoryExpenses.take(5).forEach { entry ->
                val style = CategoryIconMapper.styleFor(entry.category)
                val percentage = ((entry.totalMinor * 100L) / safeExpenseTotal).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(style.containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = style.icon,
                            contentDescription = null,
                            tint = style.tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.category.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.transactionCount} transaction(s) · $percentage%",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.secondaryText
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatMinorLkr(entry.totalMinor),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            .tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewSpendingCard(preview: DashboardPreviewSample) {
    val extendedColors = SmartFinTheme.extendedColors
    val barHeights = listOf(42.dp, 58.dp, 34.dp, 66.dp, 48.dp, 30.dp)

    SmartFinCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = preview.spendTotal,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    letterSpacing = (-0.6).sp
                ).tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = preview.spendNote,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp
                ),
                color = extendedColors.secondaryText
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            barHeights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(h)
                        .clip(SmartFinShapeTokens.SmallBadge)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(
                                alpha = if (idx == barHeights.lastIndex) 1f else 0.18f
                            )
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SmartFinShapeTokens.Pill)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.41f)
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .weight(0.23f)
                    .height(8.dp)
                    .background(extendedColors.warning)
            )
            Box(
                modifier = Modifier
                    .weight(0.36f)
                    .height(8.dp)
                    .background(extendedColors.income)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
        ) {
            PreviewLegendItem("Food & Dining", "LKR 8,200", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            PreviewLegendItem("Transport", "LKR 4,600", extendedColors.warning, Modifier.weight(1f))
            PreviewLegendItem("Bills & Other", "LKR 7,200", extendedColors.income, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PreviewLegendItem(
    name: String,
    amount: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(SmartFinShapeTokens.Pill)
                    .background(dotColor)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp
                ),
                color = extendedColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                .tabularNumbers(),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PreviewBudgetsCard(onOpenBudgets: () -> Unit) {
    val extendedColors = SmartFinTheme.extendedColors
    SmartFinCard {
        PreviewBudgetRow(
            name = "Food & Dining",
            percent = "68%",
            spent = "LKR 8,200 of 12,000",
            progress = 0.68f,
            icon = Icons.Outlined.Restaurant,
            tint = extendedColors.warningText,
            iconBg = extendedColors.warningContainer,
            barColor = extendedColors.warning
        )
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
        PreviewBudgetRow(
            name = "Transport",
            percent = "66%",
            spent = "LKR 4,600 of 7,000",
            progress = 0.66f,
            icon = Icons.Outlined.DirectionsBus,
            tint = extendedColors.accent,
            iconBg = extendedColors.primarySoft,
            barColor = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
        HorizontalDivider(thickness = 1.dp, color = extendedColors.border)
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                .clip(SmartFinShapeTokens.Pill)
                .clickable(onClick = onOpenBudgets),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "View all budgets",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = extendedColors.accent
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = extendedColors.accent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun PreviewBudgetRow(
    name: String,
    percent: String,
    spent: String,
    progress: Float,
    icon: ImageVector,
    tint: Color,
    iconBg: Color,
    barColor: Color
) {
    val extendedColors = SmartFinTheme.extendedColors
    Column(verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(SmartFinShapeTokens.SmallBadge)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = percent,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    .tabularNumbers(),
                color = tint
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SmartFinShapeTokens.Pill)
                .background(extendedColors.surfaceAlt)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .clip(SmartFinShapeTokens.Pill)
                    .background(barColor)
            )
        }
        Text(
            text = spent,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp
            ).tabularNumbers(),
            color = extendedColors.secondaryText
        )
    }
}

private val previewSampleData = DashboardPreviewSample(
    balanceAmount = "LKR 45,000.00",
    balanceChip = "LKR 45,000 saved this month",
    balanceMeta = "69% of income",
    monthlyIncome = "LKR 65,000",
    monthlyExpense = "LKR 20,000",
    spendTotal = "LKR 20,000",
    spendNote = "Spent this month · 31% of income"
)

@Preview(name = "Dashboard Light", showBackground = true, heightDp = 1600)
@Composable
private fun DashboardScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        DashboardScreen(
            uiState = DashboardUiState(
                greetingPrefix = "Good Morning,",
                selectedMonthLabel = "Mar 2025",
                userDisplayName = "Kavindu",
                userEmail = "kavindu@smartfin.lk",
                previewSample = previewSampleData
            ),
            onAction = {},
            onOpenTransactions = {},
            onOpenProfile = {}
        )
    }
}

@Preview(name = "Dashboard Dark", showBackground = true, heightDp = 1600)
@Composable
private fun DashboardScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        DashboardScreen(
            uiState = DashboardUiState(
                greetingPrefix = "Good Morning,",
                selectedMonthLabel = "Mar 2025",
                userDisplayName = "Kavindu",
                userEmail = "kavindu@smartfin.lk",
                previewSample = previewSampleData
            ),
            onAction = {},
            onOpenTransactions = {},
            onOpenProfile = {}
        )
    }
}
