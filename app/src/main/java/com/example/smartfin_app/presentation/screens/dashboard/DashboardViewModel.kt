package com.example.smartfin_app.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.di.WelcomeMessageProvider
import com.example.smartfin_app.domain.model.CategoryExpenseSummary
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.FinancialSummary
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.domain.usecase.auth.LogoutUseCase
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.sync.ObserveSyncOverviewUseCase
import com.example.smartfin_app.domain.usecase.sync.ResolveTransactionConflictUseCase
import com.example.smartfin_app.domain.usecase.sync.TriggerManualSyncUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveCategoryExpensesUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveFinancialSummaryUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveRecentTransactionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Preview-only sample data matching the Pen.dev dashboard showcase.
 * Always null in production builds so sample data is never shown as real user finances.
 */
data class DashboardPreviewSample(
    val balanceAmount: String,
    val balanceChip: String,
    val balanceMeta: String,
    val monthlyIncome: String,
    val monthlyExpense: String,
    val spendTotal: String,
    val spendNote: String
)

data class DashboardUiState(
    val title: String = "Dashboard",
    val welcomeMessage: String = "",
    val currencyLabel: String = "",
    val greetingPrefix: String = currentGreetingPrefix(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedMonthLabel: String = formatMonthLabel(YearMonth.now()),
    val userDisplayName: String = "",
    val userEmail: String = "",
    val isBalanceVisible: Boolean = true,
    val showSignOutDialog: Boolean = false,
    val isSigningOut: Boolean = false,
    val signOutError: String? = null,
    val financialSummary: FinancialSummary = FinancialSummary(),
    val categoryExpenses: List<CategoryExpenseSummary> = emptyList(),
    val recentTransactions: List<TransactionWithCategory> = emptyList(),
    val isFinancialLoading: Boolean = true,
    val financialError: String? = null,
    val syncState: SyncOverviewState = SyncOverviewState(),
    val showSyncDetailsSheet: Boolean = false,
    val sampleIncome: String = CurrencyUtils.formatLkr(125_000.00),
    val sampleExpense: String = CurrencyUtils.formatLkr(48_500.00),
    val demoTapCount: Int = 0,
    val previewSample: DashboardPreviewSample? = null
)

sealed interface DashboardAction {
    data object IncrementDemoCounter : DashboardAction
    data object ResetDemoCounter : DashboardAction
    data object ToggleBalanceVisibility : DashboardAction
    data class SelectMonth(val month: YearMonth) : DashboardAction
    data object OpenSyncDetails : DashboardAction
    data object DismissSyncDetails : DashboardAction
    data object SyncNow : DashboardAction
    data class ResolveConflict(
        val transactionId: String,
        val resolution: ConflictResolution
    ) : DashboardAction
    data object RequestSignOut : DashboardAction
    data object DismissSignOutDialog : DashboardAction
    data object SignOut : DashboardAction
}

sealed interface DashboardNavigationEvent {
    data object SignedOut : DashboardNavigationEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    welcomeMessageProvider: WelcomeMessageProvider,
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val observeFinancialSummaryUseCase: ObserveFinancialSummaryUseCase,
    private val observeCategoryExpensesUseCase: ObserveCategoryExpensesUseCase,
    private val observeRecentTransactionsUseCase: ObserveRecentTransactionsUseCase,
    private val observeSyncOverviewUseCase: ObserveSyncOverviewUseCase,
    private val triggerManualSyncUseCase: TriggerManualSyncUseCase,
    private val resolveTransactionConflictUseCase: ResolveTransactionConflictUseCase
) : ViewModel() {

    private val initialUser = observeAuthStateUseCase.currentUser()
    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            welcomeMessage = welcomeMessageProvider.welcomeMessage(),
            currencyLabel = welcomeMessageProvider.currencyLabel(),
            userDisplayName = initialUser?.displayName.orEmpty(),
            userEmail = initialUser?.email.orEmpty()
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _events = Channel<DashboardNavigationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            observeAuthStateUseCase()
                .distinctUntilChanged()
                .collect { user ->
                    _uiState.update { state ->
                        if (user == null) {
                            state.copy(
                                userDisplayName = "",
                                userEmail = "",
                                financialSummary = FinancialSummary(),
                                categoryExpenses = emptyList(),
                                recentTransactions = emptyList(),
                                isFinancialLoading = false,
                                financialError = null
                            )
                        } else {
                            state.copy(
                                userDisplayName = user.displayName,
                                userEmail = user.email
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            val uidFlow = observeAuthStateUseCase()
                .map { user -> if (user?.isEmailVerified == true) user.uid else null }
                .distinctUntilChanged()
                .onEach { uid ->
                    if (uid == null) {
                        selectedMonthFlow.value = YearMonth.now()
                    }
                }

            combine(uidFlow, selectedMonthFlow) { uid, month ->
                uid to month
            }.flatMapLatest { (uid, month) ->
                if (uid == null) {
                    kotlinx.coroutines.flow.flowOf(
                        Triple(FinancialSummary(), emptyList<CategoryExpenseSummary>(), emptyList<TransactionWithCategory>())
                    )
                } else {
                    combine(
                        observeFinancialSummaryUseCase(month),
                        observeCategoryExpensesUseCase(month),
                        observeRecentTransactionsUseCase(limit = RECENT_TRANSACTIONS_LIMIT)
                    ) { summary, categoryBreakdown, recent ->
                        Triple(summary, categoryBreakdown, recent)
                    }
                }
            }.catch { throwable ->
                _uiState.update {
                    it.copy(
                        isFinancialLoading = false,
                        financialError = throwable.message ?: "Unable to load financial overview."
                    )
                }
            }.collect { (summary, categoryBreakdown, recent) ->
                _uiState.update { state ->
                    state.copy(
                        financialSummary = summary,
                        categoryExpenses = categoryBreakdown,
                        recentTransactions = recent,
                        isFinancialLoading = false,
                        financialError = null
                    )
                }
            }
        }

        viewModelScope.launch {
            observeSyncOverviewUseCase().collect { syncOverview ->
                _uiState.update { state ->
                    state.copy(syncState = syncOverview)
                }
            }
        }
    }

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

            DashboardAction.ToggleBalanceVisibility -> {
                _uiState.update { state ->
                    state.copy(isBalanceVisible = !state.isBalanceVisible)
                }
            }

            is DashboardAction.SelectMonth -> {
                selectedMonthFlow.value = action.month
                _uiState.update { state ->
                    state.copy(
                        selectedMonth = action.month,
                        selectedMonthLabel = formatMonthLabel(action.month)
                    )
                }
            }

            DashboardAction.OpenSyncDetails -> {
                _uiState.update { state -> state.copy(showSyncDetailsSheet = true) }
            }

            DashboardAction.DismissSyncDetails -> {
                _uiState.update { state -> state.copy(showSyncDetailsSheet = false) }
            }

            DashboardAction.SyncNow -> {
                viewModelScope.launch {
                    triggerManualSyncUseCase()
                }
            }

            is DashboardAction.ResolveConflict -> {
                viewModelScope.launch {
                    resolveTransactionConflictUseCase(
                        transactionId = action.transactionId,
                        resolution = action.resolution
                    )
                }
            }

            DashboardAction.RequestSignOut -> {
                _uiState.update { state -> state.copy(showSignOutDialog = true) }
            }

            DashboardAction.DismissSignOutDialog -> {
                _uiState.update { state -> state.copy(showSignOutDialog = false) }
            }

            DashboardAction.SignOut -> signOut()
        }
    }

    private fun signOut() {
        if (_uiState.value.isSigningOut) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSigningOut = true,
                    showSignOutDialog = false,
                    signOutError = null
                )
            }
            val result = logoutUseCase()
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isSigningOut = false,
                        financialSummary = FinancialSummary(),
                        categoryExpenses = emptyList(),
                        recentTransactions = emptyList()
                    )
                }
                _events.send(DashboardNavigationEvent.SignedOut)
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSigningOut = false,
                        signOutError = throwable.message ?: "Unable to sign out right now."
                    )
                }
            }
        }
    }

    fun appName(): String = AppConstants.APP_NAME

    private companion object {
        const val RECENT_TRANSACTIONS_LIMIT = 5
    }
}

private fun currentGreetingPrefix(): String {
    return when (LocalTime.now().hour) {
        in 5..11 -> "Good Morning,"
        in 12..16 -> "Good Afternoon,"
        else -> "Good Evening,"
    }
}

private fun formatMonthLabel(month: YearMonth): String {
    return month.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
}
