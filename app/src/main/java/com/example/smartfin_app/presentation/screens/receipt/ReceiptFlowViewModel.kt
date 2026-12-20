package com.example.smartfin_app.presentation.screens.receipt

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.receipt.ReceiptFormDraft
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.smartfin_app.domain.usecase.receipt.StageReceiptImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReceiptFlowState(
    val returnToFormMode: Boolean = false,
    val stagedImage: StagedReceiptImage? = null,
    val scanResult: ReceiptScanResult? = null,
    val pendingFormDraft: ReceiptFormDraft? = null
)

@HiltViewModel
class ReceiptFlowViewModel @Inject constructor(
    observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val stageReceiptImageUseCase: StageReceiptImageUseCase
) : ViewModel() {

    private val _flowState = MutableStateFlow(ReceiptFlowState())
    val flowState: StateFlow<ReceiptFlowState> = _flowState.asStateFlow()

    private var activeUserId: String? = null

    init {
        viewModelScope.launch {
            observeAuthStateUseCase()
                .map { user -> if (user?.isEmailVerified == true) user.uid else null }
                .distinctUntilChanged()
                .collect { uid ->
                    if (activeUserId != null && activeUserId != uid) {
                        clearFlow(discardFiles = true)
                    }
                    activeUserId = uid
                    if (uid == null) {
                        clearFlow(discardFiles = true)
                    }
                }
        }
    }

    fun startNewScan(returnToForm: Boolean) {
        val oldPath = _flowState.value.stagedImage?.stagingRelativePath
        _flowState.value = ReceiptFlowState(returnToFormMode = returnToForm)
        if (oldPath != null) {
            viewModelScope.launch {
                stageReceiptImageUseCase.discard(oldPath)
            }
        }
    }

    fun setStagedImage(stagedImage: StagedReceiptImage) {
        val oldPath = _flowState.value.stagedImage?.stagingRelativePath
        _flowState.update {
            it.copy(
                stagedImage = stagedImage,
                scanResult = null
            )
        }
        if (oldPath != null && oldPath != stagedImage.stagingRelativePath) {
            viewModelScope.launch {
                stageReceiptImageUseCase.discard(oldPath)
            }
        }
    }

    fun setScanResult(scanResult: ReceiptScanResult) {
        _flowState.update {
            it.copy(
                stagedImage = scanResult.stagedImage,
                scanResult = scanResult
            )
        }
    }

    fun setPendingFormDraft(draft: ReceiptFormDraft) {
        _flowState.update {
            it.copy(
                stagedImage = draft.stagedImage,
                pendingFormDraft = draft
            )
        }
    }

    fun consumePendingFormDraft(): ReceiptFormDraft? {
        val current = _flowState.value.pendingFormDraft
        if (current != null) {
            _flowState.update { it.copy(pendingFormDraft = null) }
        }
        return current
    }

    fun clearFlow(discardFiles: Boolean) {
        val path = _flowState.value.stagedImage?.stagingRelativePath
        val draftPath = _flowState.value.pendingFormDraft?.stagedImage?.stagingRelativePath
        _flowState.value = ReceiptFlowState()
        if (discardFiles) {
            viewModelScope.launch {
                stageReceiptImageUseCase.discard(path)
                if (draftPath != null && draftPath != path) {
                    stageReceiptImageUseCase.discard(draftPath)
                }
            }
        }
    }

    fun resolveStagedFile(relativePath: String): File? =
        stageReceiptImageUseCase.resolveStagedFile(relativePath)

    suspend fun loadBitmapSafely(file: File): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }
}
