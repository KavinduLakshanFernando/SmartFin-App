package com.example.smartfin_app.presentation.screens.receipt.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.StageReceiptImageUseCase
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.theme.DarkNavy
import com.example.smartfin_app.presentation.theme.DarkSurface
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceiptScannerUiState(
    val hasCameraPermission: Boolean = false,
    val hasCameraHardware: Boolean = true,
    val isFlashEnabled: Boolean = false,
    val isFlashSupported: Boolean = false,
    val isProcessingInput: Boolean = false,
    val errorMessage: String? = null
)

sealed interface ReceiptScannerEvent {
    data class ImageStaged(val stagedImage: StagedReceiptImage) : ReceiptScannerEvent
}

@HiltViewModel
class ReceiptScannerViewModel @Inject constructor(
    private val stageReceiptImageUseCase: StageReceiptImageUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptScannerUiState())
    val uiState: StateFlow<ReceiptScannerUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReceiptScannerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun updatePermission(granted: Boolean) {
        _uiState.update { it.copy(hasCameraPermission = granted, errorMessage = null) }
    }

    fun updateCameraHardwareState(available: Boolean, flashSupported: Boolean) {
        _uiState.update {
            it.copy(
                hasCameraHardware = available,
                isFlashSupported = flashSupported,
                isFlashEnabled = if (flashSupported) it.isFlashEnabled else false
            )
        }
    }

    fun toggleFlash() {
        _uiState.update {
            if (!it.isFlashSupported) it else it.copy(isFlashEnabled = !it.isFlashEnabled)
        }
    }

    fun setProcessing(processing: Boolean) {
        _uiState.update { it.copy(isProcessingInput = processing, errorMessage = null) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(isProcessingInput = false, errorMessage = message) }
    }

    fun createCaptureTempFile(): File? = stageReceiptImageUseCase.createCameraTempFile()

    fun onPhotoCaptured(tempFile: File) {
        if (_uiState.value.isProcessingInput) return
        _uiState.update { it.copy(isProcessingInput = true, errorMessage = null) }
        viewModelScope.launch {
            stageReceiptImageUseCase.fromCapturedFile(tempFile)
                .onSuccess { staged ->
                    _uiState.update { it.copy(isProcessingInput = false) }
                    _events.send(ReceiptScannerEvent.ImageStaged(staged))
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingInput = false,
                            errorMessage = err.message ?: "Unable to prepare captured photo."
                        )
                    }
                }
        }
    }

    fun onGalleryImageSelected(uriString: String) {
        if (_uiState.value.isProcessingInput) return
        _uiState.update { it.copy(isProcessingInput = true, errorMessage = null) }
        viewModelScope.launch {
            stageReceiptImageUseCase.fromUriString(uriString)
                .onSuccess { staged ->
                    _uiState.update { it.copy(isProcessingInput = false) }
                    _events.send(ReceiptScannerEvent.ImageStaged(staged))
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingInput = false,
                            errorMessage = err.message ?: "Unable to import selected image."
                        )
                    }
                }
        }
    }
}

@Composable
fun ReceiptScannerRoute(
    onBack: () -> Unit,
    onImageStaged: (StagedReceiptImage) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptScannerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val hasCameraFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    val initialGranted = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(initialGranted, hasCameraFeature) {
        viewModel.updatePermission(initialGranted)
        viewModel.updateCameraHardwareState(available = hasCameraFeature, flashSupported = false)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updatePermission(granted)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onGalleryImageSelected(uri.toString())
        }
    }

    LaunchedEffect(hasCameraFeature) {
        if (hasCameraFeature && !initialGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ReceiptScannerEvent.ImageStaged -> onImageStaged(event.stagedImage)
            }
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val previewView = remember(context) { PreviewView(context) }

    LaunchedEffect(boundCamera, uiState.isFlashEnabled) {
        boundCamera?.cameraControl?.enableTorch(uiState.isFlashEnabled)
    }

    if (hasCameraFeature && uiState.hasCameraPermission) {
        DisposableEffect(lifecycleOwner, previewView) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val executor = ContextCompat.getMainExecutor(context)
            var activeProvider: ProcessCameraProvider? = null

            val listener = Runnable {
                runCatching {
                    val provider = providerFuture.get()
                    activeProvider = provider
                    val preview = CameraXPreview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .build()

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture
                    )
                    imageCapture = capture
                    boundCamera = camera
                    viewModel.updateCameraHardwareState(
                        available = true,
                        flashSupported = camera.cameraInfo.hasFlashUnit()
                    )
                }.onFailure {
                    viewModel.updateCameraHardwareState(available = false, flashSupported = false)
                }
            }

            providerFuture.addListener(listener, executor)

            onDispose {
                runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                runCatching { activeProvider?.unbindAll() }
                imageCapture = null
                boundCamera = null
            }
        }
    }

    ReceiptScannerScreen(
        uiState = uiState,
        cameraPreviewContent = {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        },
        onBack = onBack,
        onCaptureClick = {
            val capture = imageCapture
            val captureFile = viewModel.createCaptureTempFile()
            if (capture == null || captureFile == null) {
                viewModel.reportError("Camera is not ready. You can import a receipt from Gallery.")
                return@ReceiptScannerScreen
            }
            viewModel.setProcessing(true)
            val outputOptions = ImageCapture.OutputFileOptions.Builder(captureFile).build()
            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        viewModel.setProcessing(false)
                        viewModel.onPhotoCaptured(captureFile)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        runCatching { captureFile.delete() }
                        viewModel.reportError("Capture failed. Try again or import from Gallery.")
                    }
                }
            )
        },
        onToggleFlash = viewModel::toggleFlash,
        onOpenGallery = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onRequestPermission = {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        },
        modifier = modifier
    )
}

@Composable
fun ReceiptScannerScreen(
    uiState: ReceiptScannerUiState,
    cameraPreviewContent: @Composable () -> Unit,
    onBack: () -> Unit,
    onCaptureClick: () -> Unit,
    onToggleFlash: () -> Unit,
    onOpenGallery: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkNavy)
    ) {
        // Scanner Top Bar matching Pen A6WDZW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.defaultMinSize(
                    minWidth = SmartFinDimens.minTouchTarget,
                    minHeight = SmartFinDimens.minTouchTarget
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close scanner",
                    tint = OnPrimaryWhite
                )
            }
            Text(
                text = "Scan receipt",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = OnPrimaryWhite,
                modifier = Modifier.weight(1f)
            )
        }

        // Camera Preview / Fallback Frame Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(DarkNavy),
            contentAlignment = Alignment.Center
        ) {
            when {
                !uiState.hasCameraHardware -> {
                    ScannerFallbackPanel(
                        title = "Camera unavailable",
                        message = "This device has no available camera. Import a receipt photo from your gallery to scan it offline.",
                        primaryActionLabel = "Import from Gallery",
                        onPrimaryAction = onOpenGallery
                    )
                }

                !uiState.hasCameraPermission -> {
                    ScannerFallbackPanel(
                        title = "Camera permission required",
                        message = "Allow camera access to capture receipts, or pick an existing receipt image from your gallery.",
                        primaryActionLabel = "Grant Camera Permission",
                        onPrimaryAction = onRequestPermission,
                        secondaryActionLabel = "Import from Gallery",
                        onSecondaryAction = onOpenGallery
                    )
                }

                else -> {
                    cameraPreviewContent()
                    // Scanning guide frame overlay from Pen A6WDZW
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.5.dp,
                                    color = OnPrimaryWhite.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                        )
                        Surface(
                            shape = SmartFinShapeTokens.Pill,
                            color = DarkNavy.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusStrong,
                                    contentDescription = null,
                                    tint = OnPrimaryWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Position your receipt inside the frame",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnPrimaryWhite
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isProcessingInput) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkNavy.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = OnPrimaryWhite)
                }
            }
        }

        // Scanner Controls Sheet (DarkSurface matching Z7MuzO in A6WDZW)
        Surface(
            color = DarkSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.errorMessage != null) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SmartFinTheme.extendedColors.expenseText,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Hold steady in even lighting. On-device ML Kit extracts merchant, date, and LKR total.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScannerRoundControl(
                        label = "Gallery",
                        icon = Icons.Outlined.PhotoLibrary,
                        enabled = !uiState.isProcessingInput,
                        onClick = onOpenGallery
                    )

                    val canCapture = uiState.hasCameraHardware &&
                        uiState.hasCameraPermission &&
                        !uiState.isProcessingInput
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, OnPrimaryWhite, CircleShape)
                            .clickable(
                                enabled = canCapture,
                                role = Role.Button,
                                onClickLabel = "Capture receipt photo",
                                onClick = onCaptureClick
                            )
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    if (canCapture) OnPrimaryWhite else OnPrimaryWhite.copy(alpha = 0.35f)
                                )
                        )
                    }

                    ScannerRoundControl(
                        label = if (uiState.isFlashEnabled) "Flash On" else "Flashlight",
                        icon = if (uiState.isFlashEnabled) {
                            Icons.Outlined.FlashlightOn
                        } else {
                            Icons.Outlined.FlashlightOff
                        },
                        enabled = uiState.isFlashSupported && !uiState.isProcessingInput,
                        onClick = onToggleFlash
                    )
                }

                Surface(
                    shape = SmartFinShapeTokens.Pill,
                    color = OnPrimaryWhite.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, OnPrimaryWhite.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = SmartFinDimens.buttonHeight)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(enabled = !uiState.isProcessingInput, onClick = onOpenGallery)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = OnPrimaryWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Import from Gallery",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnPrimaryWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerRoundControl(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = OnPrimaryWhite.copy(alpha = if (enabled) 0.12f else 0.05f),
            modifier = Modifier
                .size(SmartFinDimens.minTouchTarget)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) OnPrimaryWhite else OnPrimaryWhite.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8)
        )
    }
}

@Composable
private fun ScannerFallbackPanel(
    title: String,
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(SmartFinDimens.spacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(OnPrimaryWhite.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.NoPhotography,
                contentDescription = null,
                tint = OnPrimaryWhite,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = OnPrimaryWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        SmartFinButton(
            text = primaryActionLabel,
            onClick = onPrimaryAction
        )
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            SmartFinOutlinedButton(
                text = secondaryActionLabel,
                onClick = onSecondaryAction
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptScannerLightPreview() {
    SmartFinTheme(darkTheme = false) {
        ReceiptScannerScreen(
            uiState = ReceiptScannerUiState(hasCameraPermission = true, hasCameraHardware = true, isFlashSupported = true),
            cameraPreviewContent = {},
            onBack = {},
            onCaptureClick = {},
            onToggleFlash = {},
            onOpenGallery = {},
            onRequestPermission = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptScannerFallbackDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ReceiptScannerScreen(
            uiState = ReceiptScannerUiState(hasCameraPermission = false, hasCameraHardware = false),
            cameraPreviewContent = {},
            onBack = {},
            onCaptureClick = {},
            onToggleFlash = {},
            onOpenGallery = {},
            onRequestPermission = {}
        )
    }
}
