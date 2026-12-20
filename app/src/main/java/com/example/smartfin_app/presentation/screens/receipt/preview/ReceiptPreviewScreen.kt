package com.example.smartfin_app.presentation.screens.receipt.preview

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.receipt.StageReceiptImageUseCase
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class ReceiptPreviewViewModel @Inject constructor(
    private val stageReceiptImageUseCase: StageReceiptImageUseCase
) : ViewModel() {

    fun rotate(
        stagedImage: StagedReceiptImage,
        onRotated: (StagedReceiptImage) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            stageReceiptImageUseCase.rotate(stagedImage, deltaDegrees = 90)
                .onSuccess(onRotated)
                .onFailure { onError(it.message ?: "Unable to rotate receipt image.") }
        }
    }

    fun resolveFile(relativePath: String): File? =
        stageReceiptImageUseCase.resolveStagedFile(relativePath)
}

@Composable
fun ReceiptPreviewRoute(
    stagedImage: StagedReceiptImage?,
    loadBitmap: suspend (File) -> Bitmap?,
    onImageUpdated: (StagedReceiptImage) -> Unit,
    onRetake: () -> Unit,
    onProceedToOcr: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptPreviewViewModel = hiltViewModel()
) {
    var previewBitmap by remember(stagedImage?.stagingRelativePath, stagedImage?.imageHash) {
        mutableStateOf<Bitmap?>(null)
    }
    var isLoadingBitmap by remember(stagedImage?.stagingRelativePath, stagedImage?.imageHash) {
        mutableStateOf(true)
    }
    var isRotating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(stagedImage?.stagingRelativePath, stagedImage?.imageHash) {
        isLoadingBitmap = true
        errorMessage = null
        if (stagedImage == null) {
            previewBitmap = null
            isLoadingBitmap = false
            errorMessage = "No receipt image selected."
            return@LaunchedEffect
        }
        val file = viewModel.resolveFile(stagedImage.stagingRelativePath)
        val decoded = if (file != null) loadBitmap(file) else null
        previewBitmap = decoded
        isLoadingBitmap = false
        if (decoded == null) {
            errorMessage = "The selected receipt image appears corrupted or missing."
        }
    }

    ReceiptPreviewScreen(
        stagedImage = stagedImage,
        bitmap = previewBitmap,
        isLoading = isLoadingBitmap,
        isRotating = isRotating,
        errorMessage = errorMessage,
        onRetake = onRetake,
        onRotateClick = {
            if (stagedImage != null && !isRotating) {
                isRotating = true
                errorMessage = null
                viewModel.rotate(
                    stagedImage = stagedImage,
                    onRotated = { updated ->
                        isRotating = false
                        onImageUpdated(updated)
                    },
                    onError = { err ->
                        isRotating = false
                        errorMessage = err
                    }
                )
            }
        },
        onProceedToOcr = onProceedToOcr,
        modifier = modifier
    )
}

@Composable
fun ReceiptPreviewScreen(
    stagedImage: StagedReceiptImage?,
    bitmap: Bitmap?,
    isLoading: Boolean,
    isRotating: Boolean,
    errorMessage: String?,
    onRetake: () -> Unit,
    onRotateClick: () -> Unit,
    onProceedToOcr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = "Preview receipt",
                onNavigationClick = onRetake,
                actions = {
                    if (stagedImage != null && errorMessage == null) {
                        IconButton(
                            onClick = onRotateClick,
                            enabled = !isRotating && !isLoading
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate 90 degrees",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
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
                    SmartFinOutlinedButton(
                        text = "Retake",
                        onClick = onRetake,
                        enabled = !isRotating,
                        fillMaxWidth = false,
                        modifier = Modifier.weight(1f)
                    )
                    SmartFinButton(
                        text = "Scan Receipt",
                        onClick = onProceedToOcr,
                        enabled = stagedImage != null && bitmap != null && errorMessage == null && !isRotating,
                        fillMaxWidth = false,
                        leadingIcon = Icons.Outlined.DocumentScanner,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(SmartFinDimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Check that the merchant name, date, and total are sharp and upright before scanning.",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.secondaryText,
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(SmartFinShapeTokens.Card)
                    .background(extendedColors.surfaceAlt),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading || isRotating -> {
                        SmartFinLoadingIndicator(
                            message = if (isRotating) "Rotating image..." else "Preparing preview..."
                        )
                    }

                    errorMessage != null -> {
                        SmartFinErrorState(
                            title = "Preview unavailable",
                            message = errorMessage,
                            actionLabel = "Retake / Reselect",
                            onActionClick = onRetake,
                            modifier = Modifier.padding(SmartFinDimens.spacingMd)
                        )
                    }

                    bitmap != null -> {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured receipt preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = "Missing image",
                            tint = extendedColors.secondaryText
                        )
                    }
                }
            }

            if (stagedImage != null && errorMessage == null) {
                val kb = (stagedImage.fileSize / 1024L).coerceAtLeast(1L)
                Text(
                    text = "${stagedImage.widthPx} × ${stagedImage.heightPx}px · $kb KB · Ready for offline ML Kit",
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.secondaryText
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptPreviewLightPreview() {
    SmartFinTheme(darkTheme = false) {
        ReceiptPreviewScreen(
            stagedImage = StagedReceiptImage("1", "s/1.jpg", "image/jpeg", 245_000L, "abc", 1200, 1600),
            bitmap = null,
            isLoading = false,
            isRotating = false,
            errorMessage = null,
            onRetake = {},
            onRotateClick = {},
            onProceedToOcr = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptPreviewErrorDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ReceiptPreviewScreen(
            stagedImage = null,
            bitmap = null,
            isLoading = false,
            isRotating = false,
            errorMessage = "The selected receipt image appears corrupted or unreadable.",
            onRetake = {},
            onRotateClick = {},
            onProceedToOcr = {}
        )
    }
}
