package com.example.smartfin_app.presentation.screens.receipt.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.smartfin_app.domain.usecase.receipt.ObserveReceiptAttachmentUseCase
import com.example.smartfin_app.domain.usecase.receipt.StageReceiptImageUseCase
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltViewModel
class ReceiptViewerViewModel @Inject constructor(
    private val observeReceiptAttachmentUseCase: ObserveReceiptAttachmentUseCase,
    private val stageReceiptImageUseCase: StageReceiptImageUseCase
) : ViewModel() {

    fun resolveFile(relativePath: String, isStaged: Boolean): File? {
        return if (isStaged) {
            stageReceiptImageUseCase.resolveStagedFile(relativePath)
        } else {
            observeReceiptAttachmentUseCase.resolveReadableFile(relativePath)
        }
    }
}

@Composable
fun ReceiptViewerRoute(
    relativePath: String,
    isStaged: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptViewerViewModel = hiltViewModel()
) {
    var bitmap by remember(relativePath, isStaged) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(relativePath, isStaged) { mutableStateOf(true) }

    LaunchedEffect(relativePath, isStaged) {
        isLoading = true
        val file = viewModel.resolveFile(relativePath, isStaged)
        bitmap = withContext(Dispatchers.IO) {
            if (file != null && file.exists() && file.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
        isLoading = false
    }

    ReceiptViewerScreen(
        bitmap = bitmap,
        isLoading = isLoading,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ReceiptViewerScreen(
    bitmap: Bitmap?,
    isLoading: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartFinTopAppBar(
                title = "Receipt image",
                onNavigationClick = onBack,
                actions = {
                    if (bitmap != null) {
                        IconButton(
                            onClick = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2f
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ZoomIn,
                                contentDescription = "Toggle zoom",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SmartFinTheme.extendedColors.surfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> SmartFinLoadingIndicator(message = "Loading receipt...")
                bitmap == null -> SmartFinErrorState(
                    title = "Receipt image unavailable",
                    message = "This local receipt attachment could not be found on this device.",
                    actionLabel = "Go Back",
                    onActionClick = onBack,
                    modifier = Modifier.padding(SmartFinDimens.spacingMd)
                )
                else -> Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Full receipt image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReceiptViewerMissingDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ReceiptViewerScreen(
            bitmap = null,
            isLoading = false,
            onBack = {}
        )
    }
}
