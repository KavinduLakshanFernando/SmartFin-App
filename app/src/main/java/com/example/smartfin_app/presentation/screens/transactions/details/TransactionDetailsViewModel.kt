package com.example.smartfin_app.presentation.screens.transactions.details

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.TransactionConflict
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment
import com.example.smartfin_app.domain.usecase.receipt.ObserveReceiptAttachmentUseCase
import com.example.smartfin_app.domain.usecase.sync.ObserveSyncOverviewUseCase
import com.example.smartfin_app.domain.usecase.sync.ResolveTransactionConflictUseCase
import com.example.smartfin_app.domain.usecase.transaction.DeleteTransactionUseCase
import com.example.smartfin_app.domain.usecase.transaction.GetTransactionByIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TransactionDetailsUiState(
    val transactionId: String? = null,
    val item: TransactionWithCategory? = null,
    val conflict: TransactionConflict? = null,
    val receiptAttachment: ReceiptAttachment? = null,
    val isReceiptImageMissing: Boolean = false,
    val isLoading: Boolean = true,
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

sealed interface TransactionDetailsEvent {
    data object Deleted : TransactionDetailsEvent
}

private data class DetailsActionState(
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionDetailsViewModel @Inject constructor(
    private val getTransactionByIdUseCase: GetTransactionByIdUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val observeSyncOverviewUseCase: ObserveSyncOverviewUseCase,
    private val resolveTransactionConflictUseCase: ResolveTransactionConflictUseCase,
    private val observeReceiptAttachmentUseCase: ObserveReceiptAttachmentUseCase
) : ViewModel() {

    private val transactionIdFlow = MutableStateFlow<String?>(null)
    private val actionState = MutableStateFlow(DetailsActionState())

    private val _events = Channel<TransactionDetailsEvent>(Channel.BUFFERED)
    val events: Flow<TransactionDetailsEvent> = _events.receiveAsFlow()

    private val attachmentFlow: Flow<Pair<ReceiptAttachment?, Boolean>> =
        transactionIdFlow.flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf(null to false)
            } else {
                observeReceiptAttachmentUseCase(id).map { attachment ->
                    if (attachment == null) {
                        null to false
                    } else {
                        val file = observeReceiptAttachmentUseCase.resolveReadableFile(attachment.relativeFilePath)
                        attachment to (file == null)
                    }
                }
            }
        }

    val uiState: StateFlow<TransactionDetailsUiState> = combine(
        transactionIdFlow,
        transactionIdFlow.flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf<Pair<Boolean, TransactionWithCategory?>>(true to null)
            } else {
                getTransactionByIdUseCase.observe(id)
                    .map { item -> false to item }
            }
        }.catch { throwable ->
            actionState.update {
                it.copy(errorMessage = throwable.message ?: "Unable to load transaction details.")
            }
            emit(false to null)
        },
        observeSyncOverviewUseCase(),
        attachmentFlow,
        actionState
    ) { id, loadedPair, syncOverview, attachmentPair, actions ->
        val (stillWaitingForId, item) = loadedPair
        val (attachment, isMissing) = attachmentPair
        val matchingConflict = if (id != null) {
            syncOverview.conflicts.find { it.transactionId == id }
        } else {
            null
        }
        TransactionDetailsUiState(
            transactionId = id,
            item = item,
            conflict = matchingConflict,
            receiptAttachment = attachment,
            isReceiptImageMissing = isMissing,
            isLoading = stillWaitingForId,
            showDeleteDialog = actions.showDeleteDialog,
            isDeleting = actions.isDeleting,
            errorMessage = actions.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TransactionDetailsUiState(isLoading = true)
    )

    suspend fun loadReceiptThumbnail(relativePath: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = observeReceiptAttachmentUseCase.resolveReadableFile(relativePath) ?: return@withContext null
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun loadTransaction(transactionId: String) {
        if (transactionIdFlow.value == transactionId) return
        actionState.value = DetailsActionState()
        transactionIdFlow.value = transactionId
    }

    fun requestDelete() {
        val current = uiState.value
        if (current.item == null || current.isDeleting) return
        actionState.update { it.copy(showDeleteDialog = true, errorMessage = null) }
    }

    fun dismissDeleteDialog() {
        if (actionState.value.isDeleting) return
        actionState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        val targetId = transactionIdFlow.value ?: return
        if (actionState.value.isDeleting) return

        actionState.update { it.copy(isDeleting = true, errorMessage = null) }

        viewModelScope.launch {
            deleteTransactionUseCase(targetId)
                .onSuccess {
                    actionState.update {
                        it.copy(
                            isDeleting = false,
                            showDeleteDialog = false,
                            errorMessage = null
                        )
                    }
                    _events.send(TransactionDetailsEvent.Deleted)
                }
                .onFailure { throwable ->
                    actionState.update {
                        it.copy(
                            isDeleting = false,
                            showDeleteDialog = false,
                            errorMessage = throwable.message ?: "Unable to delete transaction."
                        )
                    }
                }
        }
    }

    fun resolveConflict(resolution: ConflictResolution) {
        val targetId = transactionIdFlow.value ?: return
        viewModelScope.launch {
            resolveTransactionConflictUseCase(targetId, resolution)
                .onFailure { throwable ->
                    actionState.update {
                        it.copy(errorMessage = throwable.message ?: "Unable to resolve conflict.")
                    }
                }
        }
    }
}
