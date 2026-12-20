package com.example.smartfin_app.presentation.screens.receipt.processing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.receipt.OcrTextLine
import com.example.smartfin_app.domain.model.receipt.ParsedReceipt
import com.example.smartfin_app.domain.model.receipt.ReceiptFieldUncertainty
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.ScanReceiptUseCase
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceiptProcessingUiState(
    val activeStagingId: String? = null,
    val isScanning: Boolean = true,
    val errorMessage: String? = null
)

sealed interface ReceiptProcessingEvent {
    data class Completed(val result: ReceiptScanResult) : ReceiptProcessingEvent
}

@HiltViewModel
class ReceiptProcessingViewModel @Inject constructor(
    private val scanReceiptUseCase: ScanReceiptUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptProcessingUiState())
    val uiState: StateFlow<ReceiptProcessingUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReceiptProcessingEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var activeJob: Job? = null

    fun startIfNeeded(stagedImage: StagedReceiptImage?) {
        if (stagedImage == null) {
            _uiState.value = ReceiptProcessingUiState(
                isScanning = false,
                errorMessage = "No receipt image available for recognition."
            )
            return
        }
        if (_uiState.value.activeStagingId == stagedImage.stagingId &&
            (activeJob?.isActive == true || _uiState.value.errorMessage == null)
        ) {
            return
        }
        runScan(stagedImage)
    }

    fun retry(stagedImage: StagedReceiptImage?) {
        if (stagedImage == null) return
        runScan(stagedImage)
    }

    fun cancelScan() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isScanning = false) }
    }

    private fun runScan(stagedImage: StagedReceiptImage) {
        activeJob?.cancel()
        _uiState.value = ReceiptProcessingUiState(
            activeStagingId = stagedImage.stagingId,
            isScanning = true,
            errorMessage = null
        )
        activeJob = viewModelScope.launch {
            scanReceiptUseCase(stagedImage)
                .onSuccess { scanResult ->
                    _uiState.update { it.copy(isScanning = false, errorMessage = null) }
                    _events.send(ReceiptProcessingEvent.Completed(scanResult))
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            errorMessage = throwable.message
                                ?: "Unable to recognize receipt text. You can retry or enter details manually."
                        )
                    }
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }
}

@Composable
fun ReceiptProcessingRoute(
    stagedImage: StagedReceiptImage?,
    onCancel: () -> Unit,
    onCompleted: (ReceiptScanResult) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptProcessingViewModel = hiltViewModel()
) {
    LaunchedEffect(stagedImage?.stagingId) {
        viewModel.startIfNeeded(stagedImage)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is ReceiptProcessingEvent.Completed) {
                onCompleted(event.result)
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ReceiptProcessingScreen(
        uiState = uiState,
        onRetry = { viewModel.retry(stagedImage) },
        onEnterManually = {
            if (stagedImage != null) {
                onCompleted(
                    ReceiptScanResult(
                        stagedImage = stagedImage,
                        ocrResult = ReceiptOcrResult("", emptyList(), emptyList<OcrTextLine>()),
                        parsedReceipt = ParsedReceipt(
                            merchantName = null,
                            receiptDate = null,
                            totalAmountMinor = null,
                            amountInput = null,
                            receiptNumber = null,
                            detectedCurrency = "LKR",
                            suggestedPaymentMethod = null,
                            suggestedCategoryId = null,
                            categorySuggestionReason = null,
                            uncertainties = setOf(
                                ReceiptFieldUncertainty.NO_TEXT_DETECTED,
                                ReceiptFieldUncertainty.MERCHANT_MISSING,
                                ReceiptFieldUncertainty.AMOUNT_MISSING,
                                ReceiptFieldUncertainty.DATE_MISSING
                            )
                        )
                    )
                )
            } else {
                onCancel()
            }
        },
        onCancel = {
            viewModel.cancelScan()
            onCancel()
        },
        modifier = modifier
    )
}

@Composable
fun ReceiptProcessingScreen(
    uiState: ReceiptProcessingUiState,
    onRetry: () -> Unit,
    onEnterManually: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = SmartFinDimens.spacingLg, vertical = SmartFinDimens.spacingMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scanning receipt",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = SmartFinShapeTokens.Pill,
                    color = extendedColors.primarySoft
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
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SmartFinDimens.spacingLg, vertical = SmartFinDimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
            ) {
                if (uiState.errorMessage != null) {
                    SmartFinButton(
                        text = "Retry OCR",
                        onClick = onRetry
                    )
                    SmartFinOutlinedButton(
                        text = "Enter Details Manually",
                        onClick = onEnterManually
                    )
                }
                SmartFinOutlinedButton(
                    text = "Cancel",
                    onClick = onCancel
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = SmartFinDimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingLg, Alignment.CenterVertically)
        ) {
            if (uiState.errorMessage != null) {
                SmartFinErrorState(
                    title = "Could not read receipt",
                    message = uiState.errorMessage,
                    actionLabel = "Retry",
                    onActionClick = onRetry
                )
            } else {
                // Receipt graphic card matching Pen TENoY / gU7hx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extendedColors.border),
                    modifier = Modifier.width(196.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(extendedColors.border)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        repeat(3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(extendedColors.border)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(extendedColors.border)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(extendedColors.accent)
                        )
                        HorizontalDivider(color = extendedColors.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(extendedColors.secondaryText.copy(alpha = 0.5f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Reading your receipt",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "On-device ML Kit is extracting the merchant, total, and date from your photo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }

                // Indeterminate honest progress indicator (no fake percentage).
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(6.dp)
                        .clip(SmartFinShapeTokens.Pill),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = extendedColors.surfaceAlt,
                    strokeCap = StrokeCap.Round
                )

                Column(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProcessingStepRow(label = "Image prepared offline", isDone = true, isActive = false)
                    ProcessingStepRow(label = "Reading text with ML Kit", isDone = false, isActive = true)
                    ProcessingStepRow(label = "Extracting merchant, total and date", isDone = false, isActive = false)
                }
            }
        }
    }
}

@Composable
private fun ProcessingStepRow(
    label: String,
    isDone: Boolean,
    isActive: Boolean
) {
    val extendedColors = SmartFinTheme.extendedColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when {
            isDone -> Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = extendedColors.incomeText,
                modifier = Modifier.size(18.dp)
            )

            isActive -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = extendedColors.accent
            )

            else -> Box(
                modifier = Modifier
                    .size(14.dp)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(extendedColors.border)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDone || isActive) {
                MaterialTheme.colorScheme.onBackground
            } else {
                extendedColors.secondaryText
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptProcessingLightPreview() {
    SmartFinTheme(darkTheme = false) {
        ReceiptProcessingScreen(
            uiState = ReceiptProcessingUiState(isScanning = true),
            onRetry = {},
            onEnterManually = {},
            onCancel = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptProcessingDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ReceiptProcessingScreen(
            uiState = ReceiptProcessingUiState(isScanning = true),
            onRetry = {},
            onEnterManually = {},
            onCancel = {}
        )
    }
}
