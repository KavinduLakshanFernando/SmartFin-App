package com.example.smartfin_app.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.di.WelcomeMessageProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardUiState(
    val title: String = "Dashboard",
    val welcomeMessage: String = "",
    val currencyLabel: String = "",
    val sampleIncome: String = CurrencyUtils.formatLkr(125_000.00),
    val sampleExpense: String = CurrencyUtils.formatLkr(48_500.00),
    val demoTapCount: Int = 0
)

sealed interface DashboardAction {
    data object IncrementDemoCounter : DashboardAction
    data object ResetDemoCounter : DashboardAction
}

/**
 * Temporary dashboard ViewModel demonstrating Hilt injection and StateFlow UDF.
 * Financial business logic will be added in later phases.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    welcomeMessageProvider: WelcomeMessageProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            welcomeMessage = welcomeMessageProvider.welcomeMessage(),
            currencyLabel = welcomeMessageProvider.currencyLabel()
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.IncrementDemoCounter -> {
                _uiState.update { state ->
                    state.copy(demoTapCount = state.demoTapCount + 1)
                }
            }

            DashboardAction.ResetDemoCounter -> {
                _uiState.update { state ->
                    state.copy(demoTapCount = 0)
                }
            }
        }
    }

    fun appName(): String = AppConstants.APP_NAME
}
