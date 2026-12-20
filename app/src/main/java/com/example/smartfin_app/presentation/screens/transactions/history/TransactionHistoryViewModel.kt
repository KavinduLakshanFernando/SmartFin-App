package com.example.smartfin_app.presentation.screens.transactions.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.DateTimeUtils
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionFilter
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.domain.usecase.transaction.ObserveTransactionsUseCase
import com.example.smartfin_app.presentation.components.DateRangePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class TransactionSortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST
}

data class TransactionDateGroup(
    val date: LocalDate,
    val label: String,
    val netMinor: Long,
    val items: List<TransactionWithCategory>
)

data class TransactionHistoryUiState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategoryId: String? = null,
    val dateRangePreset: DateRangePreset = DateRangePreset.ALL,
    val customStartDate: LocalDate? = null,
    val customEndDate: LocalDate? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST_FIRST,
    val categories: List<Category> = emptyList(),
    val transactions: List<TransactionWithCategory> = emptyList(),
    val groupedTransactions: List<TransactionDateGroup> = emptyList(),
    val totalIncomeMinor: Long = 0L,
    val totalExpenseMinor: Long = 0L,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedType != null ||
            selectedCategoryId != null ||
            dateRangePreset != DateRangePreset.ALL
}

private data class FilterCriteria(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategoryId: String? = null,
    val dateRangePreset: DateRangePreset = DateRangePreset.ALL,
    val customStartDate: LocalDate? = null,
    val customEndDate: LocalDate? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST_FIRST
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val observeTransactionsUseCase: ObserveTransactionsUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    observeAuthStateUseCase: ObserveAuthStateUseCase
) : ViewModel() {

    private val filterCriteria = MutableStateFlow(FilterCriteria())
    private val errorState = MutableStateFlow<String?>(null)

    private val authenticatedUserId: Flow<String?> = observeAuthStateUseCase()
        .map { user ->
            if (user?.isEmailVerified == true) user.uid else null
        }
        .distinctUntilChanged()
        .onEach {
            // Reset user-entered filters cleanly on account switch or sign-out.
            filterCriteria.value = FilterCriteria()
            errorState.value = null
        }

    private val categoriesFlow: Flow<List<Category>> = authenticatedUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else getCategoriesUseCase()
    }

    private val transactionsFlow: Flow<List<TransactionWithCategory>> =
        combine(authenticatedUserId, filterCriteria) { uid, criteria ->
            uid to criteria
        }.flatMapLatest { (uid, criteria) ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                val (startDate, endDate) = resolveDateRange(criteria, LocalDate.now())
                observeTransactionsUseCase(
                    TransactionFilter(
                        searchQuery = criteria.searchQuery.trim(),
                        type = criteria.selectedType,
                        categoryId = criteria.selectedCategoryId,
                        startDate = startDate,
                        endDate = endDate
                    )
                )
            }
        }.catch { throwable ->
            errorState.value = throwable.message ?: "Unable to load transactions."
            emit(emptyList())
        }

    val uiState: StateFlow<TransactionHistoryUiState> = combine(
        filterCriteria,
        categoriesFlow,
        transactionsFlow,
        errorState
    ) { criteria, categories, rawTransactions, error ->
        val visibleCategories = if (criteria.selectedType == null) {
            categories
        } else {
            categories.filter { it.type == criteria.selectedType }
        }

        val sortedTransactions = when (criteria.sortOrder) {
            TransactionSortOrder.NEWEST_FIRST -> rawTransactions.sortedWith(
                compareByDescending<TransactionWithCategory> { it.transaction.transactionDate }
                    .thenByDescending { it.transaction.createdAt }
            )

            TransactionSortOrder.OLDEST_FIRST -> rawTransactions.sortedWith(
                compareBy<TransactionWithCategory> { it.transaction.transactionDate }
                    .thenBy { it.transaction.createdAt }
            )
        }

        val incomeMinor = sortedTransactions
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountMinor }
        val expenseMinor = sortedTransactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountMinor }

        val grouped = groupTransactionsByDate(
            transactions = sortedTransactions,
            today = LocalDate.now()
        )

        TransactionHistoryUiState(
            searchQuery = criteria.searchQuery,
            selectedType = criteria.selectedType,
            selectedCategoryId = criteria.selectedCategoryId,
            dateRangePreset = criteria.dateRangePreset,
            customStartDate = criteria.customStartDate,
            customEndDate = criteria.customEndDate,
            sortOrder = criteria.sortOrder,
            categories = visibleCategories,
            transactions = sortedTransactions,
            groupedTransactions = grouped,
            totalIncomeMinor = incomeMinor,
            totalExpenseMinor = expenseMinor,
            isLoading = false,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TransactionHistoryUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        errorState.value = null
        filterCriteria.update { it.copy(searchQuery = query) }
    }

    fun onTypeSelected(type: TransactionType?) {
        errorState.value = null
        filterCriteria.update { current ->
            current.copy(
                selectedType = type,
                selectedCategoryId = null
            )
        }
    }

    fun onCategorySelected(categoryId: String?) {
        errorState.value = null
        filterCriteria.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onDatePresetSelected(preset: DateRangePreset) {
        errorState.value = null
        filterCriteria.update {
            it.copy(
                dateRangePreset = preset,
                customStartDate = if (preset == DateRangePreset.CUSTOM) it.customStartDate else null,
                customEndDate = if (preset == DateRangePreset.CUSTOM) it.customEndDate else null
            )
        }
    }

    fun onCustomDateRangeSelected(startDate: LocalDate, endDate: LocalDate) {
        errorState.value = null
        val (orderedStart, orderedEnd) = if (startDate <= endDate) {
            startDate to endDate
        } else {
            endDate to startDate
        }
        filterCriteria.update {
            it.copy(
                dateRangePreset = DateRangePreset.CUSTOM,
                customStartDate = orderedStart,
                customEndDate = orderedEnd
            )
        }
    }

    fun toggleSortOrder() {
        filterCriteria.update {
            val next = if (it.sortOrder == TransactionSortOrder.NEWEST_FIRST) {
                TransactionSortOrder.OLDEST_FIRST
            } else {
                TransactionSortOrder.NEWEST_FIRST
            }
            it.copy(sortOrder = next)
        }
    }

    fun clearFilters() {
        errorState.value = null
        filterCriteria.update {
            FilterCriteria(sortOrder = it.sortOrder)
        }
    }

    private fun resolveDateRange(
        criteria: FilterCriteria,
        today: LocalDate
    ): Pair<LocalDate?, LocalDate?> {
        return when (criteria.dateRangePreset) {
            DateRangePreset.ALL -> null to null
            DateRangePreset.THIS_MONTH -> {
                val month = YearMonth.from(today)
                month.atDay(1) to month.atEndOfMonth()
            }

            DateRangePreset.LAST_30_DAYS -> {
                today.minusDays(29) to today
            }

            DateRangePreset.CUSTOM -> {
                criteria.customStartDate to criteria.customEndDate
            }
        }
    }

    private fun groupTransactionsByDate(
        transactions: List<TransactionWithCategory>,
        today: LocalDate
    ): List<TransactionDateGroup> {
        if (transactions.isEmpty()) return emptyList()
        val groupedMap = LinkedHashMap<LocalDate, MutableList<TransactionWithCategory>>()
        for (item in transactions) {
            groupedMap.getOrPut(item.transaction.transactionDate) { mutableListOf() }.add(item)
        }
        return groupedMap.map { (date, items) ->
            val netMinor = items.sumOf { item ->
                when (item.transaction.type) {
                    TransactionType.INCOME -> item.transaction.amountMinor
                    TransactionType.EXPENSE -> -item.transaction.amountMinor
                }
            }
            TransactionDateGroup(
                date = date,
                label = formatDateHeaderLabel(date, today),
                netMinor = netMinor,
                items = items
            )
        }
    }

    private fun formatDateHeaderLabel(date: LocalDate, today: LocalDate): String {
        return when (date) {
            today -> "TODAY"
            today.minusDays(1) -> "YESTERDAY"
            else -> date.format(DATE_GROUP_FORMATTER).uppercase(Locale.ENGLISH)
        }
    }

    private companion object {
        val DATE_GROUP_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern(DateTimeUtils.DISPLAY_DATE_PATTERN, Locale.ENGLISH)
    }
}
