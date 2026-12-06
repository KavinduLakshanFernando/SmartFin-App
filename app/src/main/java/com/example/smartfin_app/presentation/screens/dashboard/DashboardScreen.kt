package com.example.smartfin_app.presentation.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun DashboardRoute(
    onOpenTransactions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onOpenTransactions = onOpenTransactions,
        onOpenSettings = onOpenSettings,
        onOpenProfile = onOpenProfile
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onAction: (DashboardAction) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinScreenContainer(
        modifier = modifier,
        topBar = {
            SmartFinTopAppBar(title = uiState.title)
        },
        contentPadding = PaddingValues(
            horizontal = SmartFinDimens.spacingMd,
            vertical = SmartFinDimens.spacingSm
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
        ) {
            Text(
                text = uiState.welcomeMessage,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = uiState.currencyLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.secondaryText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                SmartFinCard(
                    modifier = Modifier.weight(1f),
                    containerColor = extendedColors.incomeContainer,
                    showBorder = false
                ) {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = uiState.sampleIncome,
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.income
                    )
                }

                SmartFinCard(
                    modifier = Modifier.weight(1f),
                    containerColor = extendedColors.expenseContainer,
                    showBorder = false
                ) {
                    Text(
                        text = "Expense",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = uiState.sampleExpense,
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.expense
                    )
                }
            }

            SmartFinCard {
                Text(
                    text = "StateFlow demo",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                Text(
                    text = "Tap count: ${uiState.demoTapCount}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = extendedColors.secondaryText
                )
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
                SmartFinButton(
                    text = "Increment",
                    onClick = { onAction(DashboardAction.IncrementDemoCounter) }
                )
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                SmartFinOutlinedButton(
                    text = "Reset",
                    onClick = { onAction(DashboardAction.ResetDemoCounter) }
                )
            }

            Text(
                text = "Navigation demo",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = SmartFinDimens.spacingXs)
            )
            SmartFinButton(
                text = "Open Transactions",
                onClick = onOpenTransactions
            )
            SmartFinOutlinedButton(
                text = "Open Settings",
                onClick = onOpenSettings
            )
            SmartFinOutlinedButton(
                text = "Open Profile",
                onClick = onOpenProfile
            )
        }
    }
}

@Preview(name = "Dashboard Light", showBackground = true)
@Composable
private fun DashboardScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        DashboardScreen(
            uiState = DashboardUiState(
                welcomeMessage = "Welcome to SmartFin",
                currencyLabel = "Sri Lankan Rupees (LKR)",
                demoTapCount = 2
            ),
            onAction = {},
            onOpenTransactions = {},
            onOpenSettings = {},
            onOpenProfile = {}
        )
    }
}
