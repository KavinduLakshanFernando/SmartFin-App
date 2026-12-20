package com.example.smartfin_app.presentation.screens.receipt.confirmation

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.PaymentMethods
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.DuplicateReceiptCheckResult
import com.example.smartfin_app.domain.model.receipt.ParsedReceipt
import com.example.smartfin_app.domain.model.receipt.ReceiptFieldUncertainty
import com.example.smartfin_app.domain.model.receipt.ReceiptFormDraft
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.CheckDuplicateReceiptUseCase
import com.example.smartfin_app.domain.usecase.receipt.SaveConfirmedReceiptExpenseUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetCategoriesUseCase
import com.example.smartfin_app.presentation.components.CategoryPicker
import com.example.smartfin_app.presentation.components.PaymentMethodPicker
import com.example.smartfin_app.presentation.components.SmartFinConfirmDialog
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinTextField
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.components.TransactionAmountField
import com.example.smartfin_app.presentation.components.TransactionDatePicker
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceiptConfirmationUiState(
    val initializedStagingId: String? = null,
    val stagedImage: StagedReceiptImage? = null,
    val returnToFormMode: Boolean = false,
    val merchantName: String = "",
    val amountInput: String = "",
    val transactionDate: LocalDate = LocalDate.now(),
    val selectedCategoryId: String? = null,
    val suggestedCategoryId: String? = null,
    val categorySuggestionReason: String? = null,
    val paymentMethod: String = PaymentMethods.defaults.first(),
    val description: String = "",
    val detectedCurrency: String? = "LKR",
    val uncertainties: Set<ReceiptFieldUncertainty> = emptySet(),
    val categories: List<Category> = emptyList(),
    val merchantError: String? = null,
    val amountError: String? = null,
    val categoryError: String? = null,
    val dateError: String? = null,
    val descriptionError: String? = null,
    val submitError: String? = null,
    val isSubmitting: Boolean = false,
    val duplicateWarning: DuplicateReceiptCheckResult? = null
)

sealed interface ReceiptConfirmationEvent {
    data class SavedTransaction(val transactionId: String) : ReceiptConfirmationEvent
    data class ApplyToExistingForm(val draft: ReceiptFormDraft) : ReceiptConfirmationEvent
}

@HiltViewModel
class ReceiptConfirmationViewModel @Inject constructor(
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val checkDuplicateReceiptUseCase: CheckDuplicateReceiptUseCase,
    private val saveConfirmedReceiptExpenseUseCase: SaveConfirmedReceiptExpenseUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptConfirmationUiState())
    val uiState: StateFlow<ReceiptConfirmationUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReceiptConfirmationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            getCategoriesUseCase(TransactionType.EXPENSE).collect { categories ->
                _uiState.update { current -> current.copy(categories = categories) }
            }
        }
    }

    fun initializeFromScan(scanResult: ReceiptScanResult?, returnToForm: Boolean) {
        if (scanResult == null) return
        val stagingId = scanResult.stagedImage.stagingId
        if (_uiState.value.initializedStagingId == stagingId) return

        val parsed = scanResult.parsedReceipt
        val noteParts = mutableListOf<String>()
        parsed.receiptNumber?.let { noteParts += "Receipt #$it" }
        if (ReceiptFieldUncertainty.FOREIGN_CURRENCY in parsed.uncertainties && parsed.detectedCurrency != null) {
            noteParts += "Original currency detected: ${parsed.detectedCurrency}"
        }

        _uiState.update { current ->
            current.copy(
                initializedStagingId = stagingId,
                stagedImage = scanResult.stagedImage,
                returnToFormMode = returnToForm,
                merchantName = parsed.merchantName.orEmpty(),
                amountInput = parsed.amountInput.orEmpty(),
                transactionDate = parsed.receiptDate ?: LocalDate.now(),
                selectedCategoryId = parsed.suggestedCategoryId,
                suggestedCategoryId = parsed.suggestedCategoryId,
                categorySuggestionReason = parsed.categorySuggestionReason,
                paymentMethod = parsed.suggestedPaymentMethod ?: PaymentMethods.defaults.first(),
                description = noteParts.joinToString(" · "),
                detectedCurrency = parsed.detectedCurrency,
                uncertainties = parsed.uncertainties,
                merchantError = null,
                amountError = null,
                categoryError = null,
                dateError = null,
                descriptionError = null,
                submitError = null,
                duplicateWarning = null,
                isSubmitting = false
            )
        }
    }

    fun onMerchantChange(value: String) {
        _uiState.update {
            it.copy(
                merchantName = value,
                merchantError = TransactionValidator.validateTitle(value),
                submitError = null
            )
        }
    }

    fun onAmountChange(value: String) {
        _uiState.update {
            it.copy(
                amountInput = value,
                amountError = TransactionValidator.validateAmountInput(value),
                submitError = null
            )
        }
    }

    fun onDateSelected(date: LocalDate) {
        _uiState.update {
            it.copy(
                transactionDate = date,
                dateError = TransactionValidator.validateDate(date),
                uncertainties = it.uncertainties - ReceiptFieldUncertainty.DATE_AMBIGUOUS - ReceiptFieldUncertainty.DATE_MISSING,
                submitError = null
            )
        }
    }

    fun onCategorySelected(category: Category) {
        _uiState.update {
            it.copy(
                selectedCategoryId = category.id,
                categoryError = TransactionValidator.validateCategory(category, TransactionType.EXPENSE),
                submitError = null
            )
        }
    }

    fun onPaymentMethodSelected(method: String) {
        _uiState.update { it.copy(paymentMethod = method, submitError = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update {
            it.copy(
                description = value,
                descriptionError = TransactionValidator.validateDescription(value),
                submitError = null
            )
        }
    }

    fun dismissDuplicateWarning() {
        _uiState.update { it.copy(duplicateWarning = null) }
    }

    fun confirmAndSave(bypassDuplicateWarning: Boolean = false) {
        val current = _uiState.value
        if (current.isSubmitting) return
        val stagedImage = current.stagedImage ?: run {
            _uiState.update { it.copy(submitError = "Receipt attachment is missing.") }
            return
        }

        val selectedCategory = current.categories.find { it.id == current.selectedCategoryId }
            ?: DefaultCategories.findById(current.selectedCategoryId ?: "")

        val merchantErr = TransactionValidator.validateTitle(current.merchantName)
        val amountErr = TransactionValidator.validateAmountInput(current.amountInput)
        val categoryErr = TransactionValidator.validateCategory(selectedCategory, TransactionType.EXPENSE)
        val dateErr = TransactionValidator.validateDate(current.transactionDate)
        val descErr = TransactionValidator.validateDescription(current.description)

        if (merchantErr != null || amountErr != null || categoryErr != null || dateErr != null || descErr != null) {
            _uiState.update {
                it.copy(
                    merchantError = merchantErr,
                    amountError = amountErr,
                    categoryError = categoryErr,
                    dateError = dateErr,
                    descriptionError = descErr
                )
            }
            return
        }

        if (current.returnToFormMode) {
            viewModelScope.launch {
                _events.send(
                    ReceiptConfirmationEvent.ApplyToExistingForm(
                        ReceiptFormDraft(
                            merchantName = current.merchantName.trim(),
                            amountInput = current.amountInput,
                            transactionDate = current.transactionDate,
                            categoryId = selectedCategory?.id,
                            paymentMethod = current.paymentMethod,
                            description = current.description.trim().takeIf { it.isNotEmpty() },
                            stagedImage = stagedImage
                        )
                    )
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, submitError = null, duplicateWarning = null) }

        viewModelScope.launch {
            if (!bypassDuplicateWarning) {
                val dupCheck = checkDuplicateReceiptUseCase(
                    imageHash = stagedImage.imageHash,
                    merchantName = current.merchantName,
                    transactionDate = current.transactionDate,
                    amountInput = current.amountInput
                )
                if (dupCheck.hasWarning) {
                    _uiState.update {
                        it.copy(isSubmitting = false, duplicateWarning = dupCheck)
                    }
                    return@launch
                }
            }

            saveConfirmedReceiptExpenseUseCase(
                title = current.merchantName,
                amountInput = current.amountInput,
                categoryId = selectedCategory!!.id,
                transactionDate = current.transactionDate,
                paymentMethod = current.paymentMethod,
                description = current.description,
                stagedImage = stagedImage
            )
                .onSuccess { savedTransaction ->
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(ReceiptConfirmationEvent.SavedTransaction(savedTransaction.id))
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = throwable.message ?: "Unable to save expense."
                        )
                    }
                }
        }
    }
}

@Composable
fun ReceiptConfirmationRoute(
    scanResult: ReceiptScanResult?,
    returnToFormMode: Boolean,
    resolveStagedFile: (String) -> File?,
    loadBitmap: suspend (File) -> Bitmap?,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onViewReceiptImage: (String) -> Unit,
    onSavedTransaction: (String) -> Unit,
    onApplyDraftToForm: (ReceiptFormDraft) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptConfirmationViewModel = hiltViewModel()
) {
    LaunchedEffect(scanResult?.stagedImage?.stagingId, returnToFormMode) {
        viewModel.initializeFromScan(scanResult, returnToFormMode)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ReceiptConfirmationEvent.SavedTransaction -> onSavedTransaction(event.transactionId)
                is ReceiptConfirmationEvent.ApplyToExistingForm -> onApplyDraftToForm(event.draft)
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var thumbnailBitmap by remember(uiState.stagedImage?.stagingRelativePath) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(uiState.stagedImage?.stagingRelativePath) {
        val relPath = uiState.stagedImage?.stagingRelativePath
        val file = if (relPath != null) resolveStagedFile(relPath) else null
        thumbnailBitmap = if (file != null) loadBitmap(file) else null
    }

    ReceiptConfirmationScreen(
        uiState = uiState,
        thumbnailBitmap = thumbnailBitmap,
        onBack = onBack,
        onRescan = onRescan,
        onViewReceipt = {
            uiState.stagedImage?.stagingRelativePath?.let(onViewReceiptImage)
        },
        onMerchantChange = viewModel::onMerchantChange,
        onAmountChange = viewModel::onAmountChange,
        onDateSelected = viewModel::onDateSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onPaymentMethodSelected = viewModel::onPaymentMethodSelected,
        onDescriptionChange = viewModel::onDescriptionChange,
        onDismissDuplicateWarning = viewModel::dismissDuplicateWarning,
        onConfirmAnywayDuplicate = { viewModel.confirmAndSave(bypassDuplicateWarning = true) },
        onConfirmSave = { viewModel.confirmAndSave(bypassDuplicateWarning = false) },
        modifier = modifier
    )
}

@Composable
fun ReceiptConfirmationScreen(
    uiState: ReceiptConfirmationUiState,
    thumbnailBitmap: Bitmap?,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onViewReceipt: () -> Unit,
    onMerchantChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onCategorySelected: (Category) -> Unit,
    onPaymentMethodSelected: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDismissDuplicateWarning: () -> Unit,
    onConfirmAnywayDuplicate: () -> Unit,
    onConfirmSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val focusManager = LocalFocusManager.current

    uiState.duplicateWarning?.let { dup ->
        val dupMessage = when {
            dup.identicalImageMatch != null ->
                "This exact receipt image has already been attached to a saved expense. Do you still want to save a new transaction?"
            dup.similarTransactionMatches.isNotEmpty() -> {
                val first = dup.similarTransactionMatches.first()
                "A similar expense (\"${first.title}\" for ${CurrencyUtils.formatMinorLkr(first.amountMinor)}) already exists around this date. Save anyway?"
            }
            else -> "A possible duplicate receipt was detected. Continue?"
        }
        SmartFinConfirmDialog(
            title = "Possible duplicate receipt",
            body = dupMessage,
            confirmLabel = "Save Anyway",
            cancelLabel = "Cancel",
            onConfirm = onConfirmAnywayDuplicate,
            onDismiss = onDismissDuplicateWarning,
            isDestructive = false
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = "Review receipt",
                onNavigationClick = onBack,
                actions = {
                    Surface(
                        shape = SmartFinShapeTokens.Pill,
                        color = extendedColors.primarySoft,
                        modifier = Modifier.padding(end = SmartFinDimens.spacingMd)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = extendedColors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "ML Kit",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = extendedColors.accent
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, extendedColors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(
                            horizontal = SmartFinDimens.spacingMd,
                            vertical = SmartFinDimens.spacingSm
                        ),
                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
                ) {
                    SmartFinOutlinedButton(
                        text = "Rescan",
                        onClick = onRescan,
                        enabled = !uiState.isSubmitting,
                        fillMaxWidth = false,
                        modifier = Modifier.weight(0.42f)
                    )

                    val actionLabel = if (uiState.returnToFormMode) {
                        "Use Details"
                    } else {
                        "Confirm & Save"
                    }
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onConfirmSave()
                        },
                        enabled = !uiState.isSubmitting,
                        shape = SmartFinShapeTokens.Pill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extendedColors.expense,
                            contentColor = extendedColors.onExpense,
                            disabledContainerColor = extendedColors.expense.copy(alpha = 0.7f),
                            disabledContentColor = extendedColors.onExpense
                        ),
                        contentPadding = PaddingValues(
                            horizontal = SmartFinDimens.spacingMd,
                            vertical = SmartFinDimens.spacingXs
                        ),
                        modifier = Modifier
                            .weight(0.58f)
                            .heightIn(min = SmartFinDimens.buttonHeight)
                            .defaultMinSize(minWidth = SmartFinDimens.minTouchTarget)
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = extendedColors.onExpense
                            )
                        } else {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = SmartFinDimens.spacingMd,
                    vertical = SmartFinDimens.spacingSm
                ),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
        ) {
            val hasWarnings = uiState.uncertainties.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (hasWarnings) extendedColors.warningContainer else extendedColors.incomeContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (hasWarnings) {
                            Icons.Outlined.WarningAmber
                        } else {
                            Icons.Outlined.CheckCircle
                        },
                        contentDescription = null,
                        tint = if (hasWarnings) extendedColors.warningText else extendedColors.incomeText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = buildBannerMessage(uiState),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasWarnings) extendedColors.warningText else extendedColors.incomeText
                    )
                }
            }

            // Attached Receipt Preview Card matching Pen hxdkr / cj2hZ
            if (uiState.stagedImage != null) {
                val kb = (uiState.stagedImage.fileSize / 1024L).coerceAtLeast(1L)
                Surface(
                    shape = SmartFinShapeTokens.Input,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extendedColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmartFinShapeTokens.Input)
                        .clickable(onClick = onViewReceipt)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(extendedColors.warningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbnailBitmap != null) {
                                Image(
                                    bitmap = thumbnailBitmap.asImageBitmap(),
                                    contentDescription = "Receipt thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = extendedColors.warningText
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Receipt photo attached",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Stored locally · $kb KB · ${uiState.stagedImage.widthPx}×${uiState.stagedImage.heightPx}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extendedColors.secondaryText
                            )
                        }
                        Text(
                            text = "View",
                            style = MaterialTheme.typography.labelLarge,
                            color = extendedColors.accent,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }

            SmartFinTextField(
                value = uiState.merchantName,
                onValueChange = onMerchantChange,
                label = "Merchant / Title",
                placeholder = "e.g. Keells Super",
                enabled = !uiState.isSubmitting,
                isError = uiState.merchantError != null ||
                    ReceiptFieldUncertainty.MERCHANT_MISSING in uiState.uncertainties && uiState.merchantName.isBlank(),
                supportingText = uiState.merchantError ?: if (
                    ReceiptFieldUncertainty.MERCHANT_MISSING in uiState.uncertainties && uiState.merchantName.isBlank()
                ) {
                    "Merchant name not identified automatically. Please enter it."
                } else {
                    null
                },
                leadingIcon = Icons.Outlined.Storefront,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            )

            TransactionAmountField(
                amountText = uiState.amountInput,
                onAmountChange = onAmountChange,
                type = TransactionType.EXPENSE,
                hintText = buildAmountHint(uiState),
                enabled = !uiState.isSubmitting,
                errorText = uiState.amountError
            )

            TransactionDatePicker(
                selectedDate = uiState.transactionDate,
                onDateSelected = onDateSelected,
                enabled = !uiState.isSubmitting,
                errorText = uiState.dateError ?: when {
                    ReceiptFieldUncertainty.DATE_AMBIGUOUS in uiState.uncertainties ->
                        "Multiple dates detected on receipt. Please confirm transaction date."
                    ReceiptFieldUncertainty.DATE_MISSING in uiState.uncertainties ->
                        "Date could not be read. Defaulted to today — verify before saving."
                    else -> null
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)) {
                if (uiState.categorySuggestionReason != null) {
                    Surface(
                        shape = SmartFinShapeTokens.Pill,
                        color = extendedColors.primarySoft
                    ) {
                        Text(
                            text = "Rule-based suggestion · ${uiState.categorySuggestionReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                CategoryPicker(
                    categories = uiState.categories,
                    selectedCategoryId = uiState.selectedCategoryId,
                    transactionType = TransactionType.EXPENSE,
                    onCategorySelected = onCategorySelected,
                    enabled = !uiState.isSubmitting,
                    errorText = uiState.categoryError
                )
            }

            PaymentMethodPicker(
                selectedMethod = uiState.paymentMethod,
                onMethodSelected = onPaymentMethodSelected,
                enabled = !uiState.isSubmitting
            )

            SmartFinTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = "Description (Optional)",
                placeholder = "Receipt number or additional notes",
                enabled = !uiState.isSubmitting,
                isError = uiState.descriptionError != null,
                supportingText = uiState.descriptionError,
                singleLine = false,
                leadingIcon = Icons.AutoMirrored.Outlined.Notes,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            if (uiState.submitError != null) {
                Surface(
                    shape = SmartFinShapeTokens.Input,
                    color = extendedColors.expenseContainer,
                    border = BorderStroke(1.dp, extendedColors.expense.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(SmartFinDimens.spacingSm),
                        horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = extendedColors.expenseText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = uiState.submitError,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.expenseText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
        }
    }
}

private fun buildBannerMessage(uiState: ReceiptConfirmationUiState): String {
    return when {
        ReceiptFieldUncertainty.NO_TEXT_DETECTED in uiState.uncertainties ->
            "No Latin-script text could be extracted automatically. Enter expense details manually."
        ReceiptFieldUncertainty.FOREIGN_CURRENCY in uiState.uncertainties ->
            "Foreign currency (${uiState.detectedCurrency ?: "non-LKR"}) detected. Please enter the equivalent LKR total."
        uiState.uncertainties.isNotEmpty() ->
            "Review highlighted fields carefully and confirm before saving."
        else ->
            "Review and edit extracted details before saving your expense."
    }
}

private fun buildAmountHint(uiState: ReceiptConfirmationUiState): String {
    return when {
        ReceiptFieldUncertainty.FOREIGN_CURRENCY in uiState.uncertainties ->
            "Enter LKR equivalent (original receipt showed ${uiState.detectedCurrency ?: "foreign currency"})"
        ReceiptFieldUncertainty.AMOUNT_MULTIPLE_CANDIDATES in uiState.uncertainties ->
            "Multiple total candidates matched — verify the payable LKR total"
        ReceiptFieldUncertainty.AMOUNT_MISSING in uiState.uncertainties && uiState.amountInput.isBlank() ->
            "Total could not be verified — please enter amount in LKR"
        else -> "Confirm payable expense amount in LKR"
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptConfirmationLightPreview() {
    SmartFinTheme(darkTheme = false) {
        ReceiptConfirmationScreen(
            uiState = ReceiptConfirmationUiState(
                stagedImage = StagedReceiptImage("1", "s/1.jpg", "image/jpeg", 180_000L, "h", 1200, 1600),
                merchantName = "Keells Super",
                amountInput = "4250.00",
                selectedCategoryId = "exp_groceries",
                suggestedCategoryId = "exp_groceries",
                categorySuggestionReason = "Rule-based keyword match: 'keells'",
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

@Preview(showBackground = true)
@Composable
private fun ReceiptConfirmationDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ReceiptConfirmationScreen(
            uiState = ReceiptConfirmationUiState(
                stagedImage = StagedReceiptImage("1", "s/1.jpg", "image/jpeg", 180_000L, "h", 1200, 1600),
                merchantName = "Restaurant Ceylon",
                amountInput = "",
                uncertainties = setOf(ReceiptFieldUncertainty.FOREIGN_CURRENCY, ReceiptFieldUncertainty.AMOUNT_MISSING),
                detectedCurrency = "USD",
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
