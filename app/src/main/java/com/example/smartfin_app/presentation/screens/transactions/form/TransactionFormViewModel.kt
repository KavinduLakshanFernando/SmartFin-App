package com.example.smartfin_app.presentation.screens.transactions.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.PaymentMethods
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.ReceiptFormDraft
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.AttachReceiptToExistingTransactionUseCase
import com.example.smartfin_app.domain.usecase.receipt.SaveConfirmedReceiptExpenseUseCase
import com.example.smartfin_app.domain.usecase.transaction.AddTransactionUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetTransactionByIdUseCase
import com.example.smartfin_app.domain.usecase.transaction.UpdateTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionFormUiState(
    val isEditMode: Boolean = false,
    val transactionId: String? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val title: String = "",
    val selectedCategoryId: String? = null,
    val transactionDate: LocalDate = LocalDate.now(),
    val paymentMethod: String = PaymentMethods.defaults.first(),
    val description: String = "",
    val attachedStagedReceipt: StagedReceiptImage? = null,
    val categories: List<Category> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val notFoundError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val hasAttemptedSubmit: Boolean = false,
    val amountTouched: Boolean = false,
    val titleTouched: Boolean = false,
    val descriptionTouched: Boolean = false,
    val amountError: String? = null,
    val titleError: String? = null,
    val categoryError: String? = null,
    val dateError: String? = null,
    val descriptionError: String? = null,
    val paymentMethodError: String? = null
)

sealed interface TransactionFormEvent {
    data class Saved(val transactionId: String, val isEdit: Boolean) : TransactionFormEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionFormViewModel @Inject constructor(
    private val addTransactionUseCase: AddTransactionUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase,
    private val getTransactionByIdUseCase: GetTransactionByIdUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val saveConfirmedReceiptExpenseUseCase: SaveConfirmedReceiptExpenseUseCase,
    private val attachReceiptToExistingTransactionUseCase: AttachReceiptToExistingTransactionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionFormUiState())
    val uiState: StateFlow<TransactionFormUiState> = _uiState.asStateFlow()

    private val _events = Channel<TransactionFormEvent>(Channel.BUFFERED)
    val events: Flow<TransactionFormEvent> = _events.receiveAsFlow()

    private var activeRouteKey: String? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            _uiState
                .map { it.type }
                .distinctUntilChanged()
                .flatMapLatest { type -> getCategoriesUseCase(type) }
                .collect { categories ->
                    _uiState.update { current ->
                        val validSelection = current.selectedCategoryId
                            ?.takeIf { id -> categories.any { it.id == id } }
                        current.copy(
                            categories = categories,
                            selectedCategoryId = validSelection
                        )
                    }
                }
        }
    }

    fun initializeForAdd(type: TransactionType) {
        val key = "add_${type.name}"
        if (activeRouteKey == key) return
        activeRouteKey = key
        loadJob?.cancel()
        _uiState.value = TransactionFormUiState(
            isEditMode = false,
            transactionId = null,
            type = type,
            transactionDate = LocalDate.now(),
            paymentMethod = PaymentMethods.defaults.first(),
            categories = _uiState.value.categories.filter { it.type == type }
        )
    }

    fun initializeForEdit(transactionId: String) {
        val key = "edit_$transactionId"
        if (activeRouteKey == key) return
        activeRouteKey = key
        loadJob?.cancel()

        _uiState.value = TransactionFormUiState(
            isEditMode = true,
            transactionId = transactionId,
            isLoadingInitial = true,
            categories = _uiState.value.categories
        )

        loadJob = viewModelScope.launch {
            val existing = getTransactionByIdUseCase(transactionId)
            if (existing == null) {
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        notFoundError = "Transaction not found or belongs to another account."
                    )
                }
                return@launch
            }

            _uiState.update { current ->
                current.copy(
                    isEditMode = true,
                    transactionId = existing.id,
                    type = existing.type,
                    amountInput = CurrencyUtils.minorToInputString(existing.amountMinor),
                    title = existing.title,
                    selectedCategoryId = existing.categoryId,
                    transactionDate = existing.transactionDate,
                    paymentMethod = existing.paymentMethod ?: PaymentMethods.defaults.first(),
                    description = existing.description.orEmpty(),
                    categories = current.categories.filter { it.type == existing.type },
                    isLoadingInitial = false,
                    notFoundError = null,
                    submitError = null
                )
            }
        }
    }

    fun onAmountChange(value: String) {
        _uiState.update { current ->
            val touched = true
            current.copy(
                amountInput = value,
                amountTouched = touched,
                submitError = null,
                amountError = if (current.hasAttemptedSubmit || touched) {
                    TransactionValidator.validateAmountInput(value)
                } else {
                    null
                }
            )
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { current ->
            val touched = true
            current.copy(
                title = value,
                titleTouched = touched,
                submitError = null,
                titleError = if (current.hasAttemptedSubmit || touched) {
                    TransactionValidator.validateTitle(value)
                } else {
                    null
                }
            )
        }
    }

    fun onCategorySelected(category: Category) {
        _uiState.update { current ->
            current.copy(
                selectedCategoryId = category.id,
                submitError = null,
                categoryError = TransactionValidator.validateCategory(category, current.type)
            )
        }
    }

    fun onDateSelected(date: LocalDate) {
        _uiState.update { current ->
            current.copy(
                transactionDate = date,
                submitError = null,
                dateError = TransactionValidator.validateDate(date)
            )
        }
    }

    fun onPaymentMethodSelected(method: String) {
        _uiState.update { current ->
            current.copy(
                paymentMethod = method,
                submitError = null,
                paymentMethodError = TransactionValidator.validatePaymentMethod(method)
            )
        }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { current ->
            val touched = true
            current.copy(
                description = value,
                descriptionTouched = touched,
                submitError = null,
                descriptionError = if (current.hasAttemptedSubmit || touched) {
                    TransactionValidator.validateDescription(value)
                } else {
                    null
                }
            )
        }
    }

    fun applyReceiptDraft(draft: ReceiptFormDraft) {
        _uiState.update { current ->
            current.copy(
                title = draft.merchantName.ifBlank { current.title },
                amountInput = draft.amountInput.ifBlank { current.amountInput },
                transactionDate = draft.transactionDate ?: current.transactionDate,
                selectedCategoryId = draft.categoryId ?: current.selectedCategoryId,
                paymentMethod = draft.paymentMethod ?: current.paymentMethod,
                description = draft.description ?: current.description,
                attachedStagedReceipt = draft.stagedImage,
                amountError = null,
                titleError = null,
                categoryError = null,
                dateError = null,
                descriptionError = null,
                submitError = null
            )
        }
    }

    fun clearAttachedReceipt() {
        _uiState.update { it.copy(attachedStagedReceipt = null) }
    }

    fun submit() {
        val snapshot = _uiState.value
        if (snapshot.isSubmitting || snapshot.isLoadingInitial || snapshot.notFoundError != null) {
            return
        }

        val selectedCategory = snapshot.categories.find { it.id == snapshot.selectedCategoryId }
        val amountErr = TransactionValidator.validateAmountInput(snapshot.amountInput)
        val titleErr = TransactionValidator.validateTitle(snapshot.title)
        val categoryErr = TransactionValidator.validateCategory(selectedCategory, snapshot.type)
        val dateErr = TransactionValidator.validateDate(snapshot.transactionDate)
        val descriptionErr = TransactionValidator.validateDescription(snapshot.description)
        val paymentErr = TransactionValidator.validatePaymentMethod(snapshot.paymentMethod)

        if (amountErr != null ||
            titleErr != null ||
            categoryErr != null ||
            dateErr != null ||
            descriptionErr != null ||
            paymentErr != null
        ) {
            _uiState.update {
                it.copy(
                    hasAttemptedSubmit = true,
                    amountTouched = true,
                    titleTouched = true,
                    descriptionTouched = true,
                    amountError = amountErr,
                    titleError = titleErr,
                    categoryError = categoryErr,
                    dateError = dateErr,
                    descriptionError = descriptionErr,
                    paymentMethodError = paymentErr,
                    submitError = null
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                hasAttemptedSubmit = true,
                isSubmitting = true,
                submitError = null,
                amountError = null,
                titleError = null,
                categoryError = null,
                dateError = null,
                descriptionError = null,
                paymentMethodError = null
            )
        }

        viewModelScope.launch {
            val result = if (snapshot.isEditMode && snapshot.transactionId != null) {
                val updateResult = updateTransactionUseCase(
                    transactionId = snapshot.transactionId,
                    type = snapshot.type,
                    title = snapshot.title,
                    amountInput = snapshot.amountInput,
                    categoryId = selectedCategory!!.id,
                    transactionDate = snapshot.transactionDate,
                    paymentMethod = snapshot.paymentMethod,
                    description = snapshot.description
                )
                val staged = snapshot.attachedStagedReceipt
                if (updateResult.isSuccess && staged != null) {
                    val attachResult = attachReceiptToExistingTransactionUseCase(
                        transactionId = snapshot.transactionId,
                        stagedImage = staged
                    )
                    if (attachResult.isFailure) {
                        Result.failure(attachResult.exceptionOrNull()!!)
                    } else {
                        updateResult
                    }
                } else {
                    updateResult
                }
            } else if (snapshot.attachedStagedReceipt != null && snapshot.type == TransactionType.EXPENSE) {
                saveConfirmedReceiptExpenseUseCase(
                    title = snapshot.title,
                    amountInput = snapshot.amountInput,
                    categoryId = selectedCategory!!.id,
                    transactionDate = snapshot.transactionDate,
                    paymentMethod = snapshot.paymentMethod,
                    description = snapshot.description,
                    stagedImage = snapshot.attachedStagedReceipt
                )
            } else {
                addTransactionUseCase(
                    type = snapshot.type,
                    title = snapshot.title,
                    amountInput = snapshot.amountInput,
                    categoryId = selectedCategory!!.id,
                    transactionDate = snapshot.transactionDate,
                    paymentMethod = snapshot.paymentMethod,
                    description = snapshot.description
                )
            }

            result
                .onSuccess { saved ->
                    _uiState.update { it.copy(isSubmitting = false, submitError = null) }
                    _events.send(
                        TransactionFormEvent.Saved(
                            transactionId = saved.id,
                            isEdit = snapshot.isEditMode
                        )
                    )
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = throwable.message
                                ?: "Unable to save transaction. Please try again."
                        )
                    }
                }
        }
    }
}
