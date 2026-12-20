package com.example.smartfin_app.presentation.screens.transactions.form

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
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.receipt.ReceiptFormDraft
import com.example.smartfin_app.presentation.components.CategoryPicker
import com.example.smartfin_app.presentation.components.PaymentMethodPicker
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinTextField
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.components.TransactionAmountField
import com.example.smartfin_app.presentation.components.TransactionDatePicker
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import java.time.LocalDate

@Composable
fun AddTransactionScreen(
    type: TransactionType,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    pendingReceiptDraft: ReceiptFormDraft? = null,
    onConsumeReceiptDraft: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionFormViewModel = hiltViewModel()
) {
    LaunchedEffect(type) {
        viewModel.initializeForAdd(type)
    }

    LaunchedEffect(pendingReceiptDraft) {
        if (pendingReceiptDraft != null && type == TransactionType.EXPENSE) {
            viewModel.applyReceiptDraft(pendingReceiptDraft)
            onConsumeReceiptDraft()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is TransactionFormEvent.Saved) {
                onSaved()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TransactionFormContent(
        uiState = uiState,
        onBack = onBack,
        onAmountChange = viewModel::onAmountChange,
        onTitleChange = viewModel::onTitleChange,
        onCategorySelected = viewModel::onCategorySelected,
        onDateSelected = viewModel::onDateSelected,
        onPaymentMethodSelected = viewModel::onPaymentMethodSelected,
        onDescriptionChange = viewModel::onDescriptionChange,
        onOpenScanReceipt = onOpenScanReceipt,
        onSubmit = viewModel::submit,
        modifier = modifier
    )
}

@Composable
fun EditTransactionScreen(
    transactionId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionFormViewModel = hiltViewModel()
) {
    LaunchedEffect(transactionId) {
        viewModel.initializeForEdit(transactionId)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is TransactionFormEvent.Saved) {
                onSaved()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TransactionFormContent(
        uiState = uiState,
        onBack = onBack,
        onAmountChange = viewModel::onAmountChange,
        onTitleChange = viewModel::onTitleChange,
        onCategorySelected = viewModel::onCategorySelected,
        onDateSelected = viewModel::onDateSelected,
        onPaymentMethodSelected = viewModel::onPaymentMethodSelected,
        onDescriptionChange = viewModel::onDescriptionChange,
        onOpenScanReceipt = {},
        onSubmit = viewModel::submit,
        modifier = modifier
    )
}

@Composable
fun TransactionFormContent(
    uiState: TransactionFormUiState,
    onBack: () -> Unit,
    onAmountChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onCategorySelected: (Category) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onPaymentMethodSelected: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onOpenScanReceipt: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val focusManager = LocalFocusManager.current

    val topBarTitle = when {
        uiState.isEditMode -> "Edit Transaction"
        uiState.type == TransactionType.INCOME -> "Add Income"
        else -> "Add Expense"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = topBarTitle,
                onNavigationClick = onBack
            )
        },
        bottomBar = {
            if (!uiState.isLoadingInitial && uiState.notFoundError == null) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, extendedColors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(
                                horizontal = SmartFinDimens.spacingMd,
                                vertical = SmartFinDimens.spacingSm
                            ),
                        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
                    ) {
                        if (uiState.isEditMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
                            ) {
                                SmartFinOutlinedButton(
                                    text = "Cancel",
                                    onClick = onBack,
                                    enabled = !uiState.isSubmitting,
                                    fillMaxWidth = false,
                                    modifier = Modifier.weight(1f)
                                )
                                SmartFinButton(
                                    text = "Save Changes",
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSubmit()
                                    },
                                    isLoading = uiState.isSubmitting,
                                    fillMaxWidth = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            val buttonContainerColor = if (uiState.type == TransactionType.INCOME) {
                                extendedColors.income
                            } else {
                                extendedColors.expense
                            }
                            val buttonContentColor = if (uiState.type == TransactionType.INCOME) {
                                extendedColors.onIncome
                            } else {
                                extendedColors.onExpense
                            }
                            val actionText = if (uiState.type == TransactionType.INCOME) {
                                "Save Income"
                            } else {
                                "Save Expense"
                            }
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSubmit()
                                },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = SmartFinDimens.buttonHeight)
                                    .defaultMinSize(minWidth = SmartFinDimens.minTouchTarget),
                                shape = SmartFinShapeTokens.Pill,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = buttonContainerColor,
                                    contentColor = buttonContentColor,
                                    disabledContainerColor = buttonContainerColor.copy(alpha = 0.7f),
                                    disabledContentColor = buttonContentColor
                                ),
                                contentPadding = PaddingValues(
                                    horizontal = SmartFinDimens.spacingLg,
                                    vertical = SmartFinDimens.spacingXs
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
                                ) {
                                    if (uiState.isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = buttonContentColor
                                        )
                                    }
                                    Text(
                                        text = actionText,
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Text(
                                text = "Saved offline on this device in your local ledger.",
                                style = MaterialTheme.typography.labelSmall,
                                color = extendedColors.secondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoadingInitial -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    SmartFinLoadingIndicator(message = "Loading transaction...")
                }
            }

            uiState.notFoundError != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(SmartFinDimens.spacingMd),
                    contentAlignment = Alignment.Center
                ) {
                    SmartFinErrorState(
                        title = "Transaction unavailable",
                        message = uiState.notFoundError,
                        actionLabel = "Go Back",
                        onActionClick = onBack
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = SmartFinDimens.spacingMd,
                            vertical = SmartFinDimens.spacingMd
                        ),
                    verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
                ) {
                    if (uiState.isEditMode) {
                        val badgeColor = if (uiState.type == TransactionType.INCOME) {
                            extendedColors.incomeContainer
                        } else {
                            extendedColors.expenseContainer
                        }
                        val badgeTextColor = if (uiState.type == TransactionType.INCOME) {
                            extendedColors.incomeText
                        } else {
                            extendedColors.expenseText
                        }
                        Surface(
                            shape = SmartFinShapeTokens.Input,
                            color = badgeColor
                        ) {
                            Text(
                                text = if (uiState.type == TransactionType.INCOME) {
                                    "Editing an existing income"
                                } else {
                                    "Editing an existing expense"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeTextColor,
                                modifier = Modifier.padding(
                                    horizontal = SmartFinDimens.spacingSm,
                                    vertical = SmartFinDimens.spacingXs
                                )
                            )
                        }
                    }

                    TransactionAmountField(
                        amountText = uiState.amountInput,
                        onAmountChange = onAmountChange,
                        type = uiState.type,
                        hintText = if (uiState.type == TransactionType.INCOME) {
                            "Salary, freelance, or other earnings in LKR"
                        } else {
                            "Tap to enter amount spent in LKR"
                        },
                        enabled = !uiState.isSubmitting,
                        errorText = uiState.amountError
                    )

                    SmartFinTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        label = "Title",
                        placeholder = if (uiState.type == TransactionType.INCOME) {
                            "e.g. Monthly Salary"
                        } else {
                            "e.g. Grocery Shopping"
                        },
                        enabled = !uiState.isSubmitting,
                        isError = uiState.titleError != null,
                        supportingText = uiState.titleError,
                        leadingIcon = Icons.Outlined.Edit,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    )

                    CategoryPicker(
                        categories = uiState.categories,
                        selectedCategoryId = uiState.selectedCategoryId,
                        transactionType = uiState.type,
                        onCategorySelected = onCategorySelected,
                        enabled = !uiState.isSubmitting,
                        errorText = uiState.categoryError
                    )

                    TransactionDatePicker(
                        selectedDate = uiState.transactionDate,
                        onDateSelected = onDateSelected,
                        enabled = !uiState.isSubmitting,
                        errorText = uiState.dateError
                    )

                    PaymentMethodPicker(
                        selectedMethod = uiState.paymentMethod,
                        onMethodSelected = onPaymentMethodSelected,
                        enabled = !uiState.isSubmitting
                    )
                    if (uiState.paymentMethodError != null) {
                        Text(
                            text = uiState.paymentMethodError,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.expenseText
                        )
                    }

                    SmartFinTextField(
                        value = uiState.description,
                        onValueChange = onDescriptionChange,
                        label = "Description (Optional)",
                        placeholder = "Add a note for this transaction",
                        enabled = !uiState.isSubmitting,
                        isError = uiState.descriptionError != null,
                        supportingText = uiState.descriptionError,
                        singleLine = false,
                        leadingIcon = Icons.AutoMirrored.Outlined.Notes,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        )
                    )

                    if (!uiState.isEditMode && uiState.type == TransactionType.EXPENSE) {
                        AttachReceiptCard(
                            hasAttachment = uiState.attachedStagedReceipt != null,
                            enabled = !uiState.isSubmitting,
                            onClick = onOpenScanReceipt
                        )
                    }

                    if (uiState.submitError != null) {
                        Surface(
                            shape = SmartFinShapeTokens.Input,
                            color = extendedColors.expenseContainer,
                            border = BorderStroke(1.dp, extendedColors.expense.copy(alpha = 0.3f)),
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
    }
}

@Composable
private fun AttachReceiptCard(
    hasAttachment: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = SmartFinTheme.extendedColors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmartFinShapeTokens.Card)
            .clickable(enabled = enabled, onClick = onClick),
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
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extendedColors.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DocumentScanner,
                    contentDescription = null,
                    tint = extendedColors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasAttachment) "Receipt photo attached" else "Attach receipt",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasAttachment) {
                        "Local image staged · Tap to rescan or replace"
                    } else {
                        "Scan receipt with ML Kit or import from gallery"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.secondaryText
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open receipt scanner",
                tint = extendedColors.secondaryText
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddExpenseLightPreview() {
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

@Preview(showBackground = true)
@Composable
private fun AddIncomeDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        TransactionFormContent(
            uiState = TransactionFormUiState(
                type = TransactionType.INCOME,
                amountInput = "185000.00",
                title = "Monthly Salary",
                selectedCategoryId = "inc_salary",
                categories = DefaultCategories.byType(TransactionType.INCOME)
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
