package com.example.smartfin_app.presentation.screens.transactions.details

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.presentation.components.CategoryIconMapper
import com.example.smartfin_app.presentation.components.ConflictResolutionCard
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinConfirmDialog
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.components.TransactionSyncStatusBadge
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val detailDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@Composable
fun TransactionDetailsScreen(
    transactionId: String,
    onBack: () -> Unit,
    onEditTransaction: (String) -> Unit,
    onViewReceipt: (relativeFilePath: String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionDetailsViewModel = hiltViewModel()
) {
    LaunchedEffect(transactionId) {
        viewModel.loadTransaction(transactionId)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is TransactionDetailsEvent.Deleted) {
                onBack()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var receiptThumbnail by remember(uiState.receiptAttachment?.relativeFilePath) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(uiState.receiptAttachment?.relativeFilePath, uiState.isReceiptImageMissing) {
        val relPath = uiState.receiptAttachment?.relativeFilePath
        receiptThumbnail = if (relPath != null && !uiState.isReceiptImageMissing) {
            viewModel.loadReceiptThumbnail(relPath)
        } else {
            null
        }
    }

    TransactionDetailsContent(
        uiState = uiState,
        receiptThumbnail = receiptThumbnail,
        onBack = onBack,
        onEditClick = { onEditTransaction(transactionId) },
        onDeleteClick = viewModel::requestDelete,
        onDismissDeleteDialog = viewModel::dismissDeleteDialog,
        onConfirmDelete = viewModel::confirmDelete,
        onResolveConflict = viewModel::resolveConflict,
        onViewReceipt = {
            uiState.receiptAttachment?.relativeFilePath?.let(onViewReceipt)
        },
        modifier = modifier
    )
}

@Composable
fun TransactionDetailsContent(
    uiState: TransactionDetailsUiState,
    receiptThumbnail: Bitmap? = null,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    onResolveConflict: (ConflictResolution) -> Unit = {},
    onViewReceipt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val item = uiState.item

    if (uiState.showDeleteDialog && item != null) {
        SmartFinConfirmDialog(
            title = "Delete transaction?",
            body = "Are you sure you want to delete \"${item.transaction.title}\"? This will remove the record from your local ledger.",
            confirmLabel = "Delete",
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDeleteDialog,
            isDestructive = true,
            confirmEnabled = !uiState.isDeleting
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = "Transaction details",
                onNavigationClick = onBack
            )
        },
        bottomBar = {
            if (item != null && !uiState.isLoading) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, extendedColors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(
                                horizontal = SmartFinDimens.spacingMd,
                                vertical = SmartFinDimens.spacingSm
                            ),
                        horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
                    ) {
                        Button(
                            onClick = onDeleteClick,
                            enabled = !uiState.isDeleting,
                            shape = SmartFinShapeTokens.Pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extendedColors.expenseContainer,
                                contentColor = extendedColors.expenseText,
                                disabledContainerColor = extendedColors.surfaceAlt,
                                disabledContentColor = extendedColors.secondaryText
                            ),
                            contentPadding = PaddingValues(
                                horizontal = SmartFinDimens.spacingLg,
                                vertical = SmartFinDimens.spacingXs
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = SmartFinDimens.buttonHeight)
                                .defaultMinSize(minWidth = SmartFinDimens.minTouchTarget)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (uiState.isDeleting) "Deleting..." else "Delete",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        SmartFinButton(
                            text = "Edit",
                            onClick = onEditClick,
                            enabled = !uiState.isDeleting,
                            fillMaxWidth = false,
                            leadingIcon = Icons.Outlined.Edit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    SmartFinLoadingIndicator(message = "Loading details...")
                }
            }

            item == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(SmartFinDimens.spacingMd),
                    contentAlignment = Alignment.Center
                ) {
                    SmartFinErrorState(
                        title = "Transaction not found",
                        message = uiState.errorMessage
                            ?: "This transaction may have been deleted or belongs to another account.",
                        actionLabel = "Go Back",
                        onActionClick = onBack
                    )
                }
            }

            else -> {
                val tx = item.transaction
                val isIncome = tx.type == TransactionType.INCOME
                val categoryStyle = CategoryIconMapper.styleFor(item.category)
                val amountColor = if (isIncome) extendedColors.incomeText else extendedColors.expenseText
                val badgeBackground = if (isIncome) extendedColors.incomeContainer else extendedColors.expenseContainer
                val formattedDate = tx.transactionDate.format(detailDateFormatter)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = SmartFinDimens.spacingMd,
                            vertical = SmartFinDimens.spacingLg
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(categoryStyle.containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryStyle.icon,
                            contentDescription = item.category.name,
                            tint = categoryStyle.tint,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = CurrencyUtils.formatSignedMinorLkr(tx.amountMinor, isIncome = isIncome),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ).tabularNumbers(),
                        color = amountColor,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
                    ) {
                        Surface(
                            shape = SmartFinShapeTokens.Pill,
                            color = badgeBackground
                        ) {
                            Text(
                                text = if (isIncome) "Income" else "Expense",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = amountColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.secondaryText
                        )
                        TransactionSyncStatusBadge(status = tx.syncStatus)
                    }

                    uiState.conflict?.let { activeConflict ->
                        ConflictResolutionCard(
                            conflict = activeConflict,
                            onUseCloud = { onResolveConflict(ConflictResolution.USE_CLOUD) },
                            onKeepLocal = { onResolveConflict(ConflictResolution.KEEP_LOCAL) }
                        )
                    }

                    if (uiState.errorMessage != null) {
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
                                    text = uiState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extendedColors.expenseText
                                )
                            }
                        }
                    }

                    SmartFinCard(contentPadding = SmartFinDimens.spacingMd) {
                        DetailInfoRow(
                            label = "Transaction type",
                            value = if (isIncome) "Income" else "Expense",
                            valueColor = amountColor
                        )
                        HorizontalDivider(
                            color = extendedColors.border,
                            modifier = Modifier.padding(vertical = SmartFinDimens.spacingSm)
                        )
                        DetailInfoRow(
                            label = "Category",
                            value = item.category.name
                        )
                        HorizontalDivider(
                            color = extendedColors.border,
                            modifier = Modifier.padding(vertical = SmartFinDimens.spacingSm)
                        )
                        DetailInfoRow(
                            label = "Date",
                            value = formattedDate
                        )
                        HorizontalDivider(
                            color = extendedColors.border,
                            modifier = Modifier.padding(vertical = SmartFinDimens.spacingSm)
                        )
                        DetailInfoRow(
                            label = "Paid with",
                            value = tx.paymentMethod?.takeIf { it.isNotBlank() } ?: "Not specified"
                        )
                        HorizontalDivider(
                            color = extendedColors.border,
                            modifier = Modifier.padding(vertical = SmartFinDimens.spacingSm)
                        )
                        DetailInfoRow(
                            label = "Description",
                            value = tx.description?.takeIf { it.isNotBlank() } ?: "No description added"
                        )
                    }

                    uiState.receiptAttachment?.let { attachment ->
                        SmartFinCard(contentPadding = SmartFinDimens.spacingMd) {
                            Text(
                                text = "Receipt attachment",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

                            if (uiState.isReceiptImageMissing || receiptThumbnail == null) {
                                Surface(
                                    shape = SmartFinShapeTokens.Input,
                                    color = extendedColors.warningContainer,
                                    border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(SmartFinDimens.spacingSm),
                                        horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BrokenImage,
                                            contentDescription = null,
                                            tint = extendedColors.warningText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Receipt image is unavailable on this device. Receipt attachments remain local in this phase.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extendedColors.warningText
                                        )
                                    }
                                }
                            } else {
                                val kb = (attachment.fileSize / 1024L).coerceAtLeast(1L)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SmartFinShapeTokens.Input)
                                        .clickable(onClick = onViewReceipt)
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(extendedColors.surfaceAlt),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = receiptThumbnail.asImageBitmap(),
                                            contentDescription = "Saved receipt thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Stored locally on device",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$kb KB · Tap to zoom and inspect",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extendedColors.secondaryText
                                        )
                                    }
                                    Text(
                                        text = "View",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = extendedColors.accent
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    val extendedColors = SmartFinTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.secondaryText,
            modifier = Modifier.padding(end = SmartFinDimens.spacingMd)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

private fun sampleDetailsUiState(): TransactionDetailsUiState {
    val category = DefaultCategories.findById("exp_food")!!
    return TransactionDetailsUiState(
        transactionId = "sample-tx",
        item = TransactionWithCategory(
            transaction = Transaction(
                id = "sample-tx",
                userId = "preview",
                type = TransactionType.EXPENSE,
                amountMinor = 2_450_00L,
                categoryId = category.id,
                title = "Dinner at Harbour Court",
                description = "Family dinner after work",
                paymentMethod = "Card",
                transactionDate = LocalDate.of(2026, 12, 20),
                createdAt = 1L,
                updatedAt = 1L
            ),
            category = category
        ),
        isLoading = false
    )
}

@Preview(showBackground = true)
@Composable
private fun TransactionDetailsLightPreview() {
    SmartFinTheme(darkTheme = false) {
        TransactionDetailsContent(
            uiState = sampleDetailsUiState(),
            onBack = {},
            onEditClick = {},
            onDeleteClick = {},
            onDismissDeleteDialog = {},
            onConfirmDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TransactionDetailsDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        TransactionDetailsContent(
            uiState = sampleDetailsUiState(),
            onBack = {},
            onEditClick = {},
            onDeleteClick = {},
            onDismissDeleteDialog = {},
            onConfirmDelete = {}
        )
    }
}
