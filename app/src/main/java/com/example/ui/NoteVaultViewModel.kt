package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DownloadedFileResult
import com.example.data.NoteVaultRepository
import com.example.data.model.FileUnlock
import com.example.data.model.FolderAccent
import com.example.data.model.NoteFile
import com.example.data.model.NoteFolder
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface TransferState {
    data object Idle : TransferState
    data class Uploading(val fileName: String, val progress: Float) : TransferState
    data class Downloading(val fileName: String, val progress: Float) : TransferState
}

data class ActiveFolderSelection(
    val folder: NoteFolder,
    val fromMyFolders: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoteVaultViewModel(
    private val repository: NoteVaultRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _selectedFolder = MutableStateFlow<ActiveFolderSelection?>(null)
    val selectedFolder: StateFlow<ActiveFolderSelection?> = _selectedFolder.asStateFlow()

    private val _transferState = MutableStateFlow<TransferState>(TransferState.Idle)
    val transferState: StateFlow<TransferState> = _transferState.asStateFlow()

    private val _lastDownloadedFile = MutableStateFlow<DownloadedFileResult?>(null)
    val lastDownloadedFile: StateFlow<DownloadedFileResult?> = _lastDownloadedFile.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val myFoldersState: StateFlow<UiState<List<NoteFolder>>> =
        repository.observeMyFolders(currentUserId)
            .toUiState("আমার ফোল্ডার লোড করা যায়নি")

    val exploreFoldersState: StateFlow<UiState<List<NoteFolder>>> =
        repository.observeExploreFolders()
            .toUiState("পাবলিক নোট লোড করা যায়নি")

    val folderFilesState: StateFlow<UiState<List<NoteFile>>> =
        _selectedFolder.flatMapLatest { selection ->
            if (selection == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                val ownerFilter = if (selection.fromMyFolders) currentUserId else null
                repository.observeFilesInFolder(selection.folder.id, ownerFilter)
                    .toUiStateFlow("ফাইল তালিকা লোড করা যায়নি")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val myUnlocksState: StateFlow<UiState<List<FileUnlock>>> =
        repository.observeMyUnlocks(currentUserId)
            .toUiState("আনলক তথ্য লোড করা যায়নি")

    val incomingPaymentsState: StateFlow<UiState<List<PaymentRequest>>> =
        repository.observeIncomingPayments(currentUserId)
            .toUiState("আগত পেমেন্ট লোড করা যায়নি")

    val myPaymentsState: StateFlow<UiState<List<PaymentRequest>>> =
        repository.observeMyPayments(currentUserId)
            .toUiState("আমার পেমেন্ট লোড করা যায়নি")

    fun openFolder(folder: NoteFolder, fromMyFolders: Boolean) {
        _selectedFolder.value = ActiveFolderSelection(folder, fromMyFolders)
    }

    fun closeFolder() {
        _selectedFolder.value = null
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun clearLastDownloadedFile() {
        _lastDownloadedFile.value = null
    }

    fun createFolder(
        name: String,
        description: String,
        defaultPriceBdt: Long,
        accent: FolderAccent,
        published: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.createFolder(
                ownerName = currentUserName.ifBlank { currentUserEmail },
                name = name,
                description = description,
                defaultPriceBdt = defaultPriceBdt,
                accent = accent,
                published = published
            )
            result.onSuccess {
                _actionMessage.value = "ফোল্ডার \"$name\" তৈরি হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফোল্ডার তৈরি করা যায়নি।"
            }
        }
    }

    fun updateFolder(
        folder: NoteFolder,
        name: String,
        description: String,
        defaultPriceBdt: Long,
        accent: FolderAccent,
        published: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.updateFolder(
                folderId = folder.id,
                name = name,
                description = description,
                defaultPriceBdt = defaultPriceBdt,
                accent = accent,
                published = published
            )
            result.onSuccess {
                _selectedFolder.value?.let { current ->
                    if (current.folder.id == folder.id) {
                        _selectedFolder.value = current.copy(
                            folder = current.folder.copy(
                                name = name.trim(),
                                description = description.trim(),
                                defaultPriceBdt = defaultPriceBdt,
                                accentKey = accent.name,
                                published = published
                            )
                        )
                    }
                }
                _actionMessage.value = "ফোল্ডার আপডেট হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফোল্ডার আপডেট করা যায়নি।"
            }
        }
    }

    fun deleteFolder(folder: NoteFolder) {
        viewModelScope.launch {
            val result = repository.deleteFolder(folder.id)
            result.onSuccess {
                if (_selectedFolder.value?.folder?.id == folder.id) {
                    _selectedFolder.value = null
                }
                _actionMessage.value = "ফোল্ডার মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফোল্ডার মুছে ফেলা যায়নি।"
            }
        }
    }

    fun uploadFile(
        context: Context,
        folder: NoteFolder,
        fileUri: Uri,
        customFileName: String,
        priceBdt: Long,
        published: Boolean
    ) {
        if (_transferState.value != TransferState.Idle) return
        viewModelScope.launch {
            _transferState.value = TransferState.Uploading(
                fileName = customFileName.ifBlank { "নোট ফাইল" },
                progress = 0.05f
            )
            val result = repository.uploadNoteFile(
                context = context.applicationContext,
                folder = folder,
                fileUri = fileUri,
                customFileName = customFileName,
                priceBdt = priceBdt,
                published = published,
                ownerName = currentUserName.ifBlank { currentUserEmail },
                onProgress = { progress ->
                    _transferState.value = TransferState.Uploading(
                        fileName = customFileName.ifBlank { "নোট ফাইল" },
                        progress = progress
                    )
                }
            )
            _transferState.value = TransferState.Idle
            result.onSuccess { uploaded ->
                _actionMessage.value = "\"${uploaded.fileName}\" সফলভাবে আপলোড হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফাইল আপলোড ব্যর্থ হয়েছে।"
            }
        }
    }

    fun deleteFile(file: NoteFile) {
        viewModelScope.launch {
            val result = repository.deleteNoteFile(file)
            result.onSuccess {
                _actionMessage.value = "\"${file.fileName}\" মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফাইল মুছে ফেলা যায়নি।"
            }
        }
    }

    fun downloadFile(context: Context, file: NoteFile) {
        if (_transferState.value != TransferState.Idle) return
        viewModelScope.launch {
            _transferState.value = TransferState.Downloading(file.fileName, 0.05f)
            val result = repository.downloadNoteFile(
                context = context.applicationContext,
                file = file,
                onProgress = { progress ->
                    _transferState.value = TransferState.Downloading(file.fileName, progress)
                }
            )
            _transferState.value = TransferState.Idle
            result.onSuccess { downloaded ->
                _lastDownloadedFile.value = downloaded
                _actionMessage.value = "ডাউনলোড সম্পন্ন: ${downloaded.savedLocationLabel}"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ডাউনলোড করা যায়নি। পেমেন্ট আনলক নিশ্চিত করুন।"
            }
        }
    }

    fun submitPayment(
        file: NoteFile,
        method: PaymentMethod,
        senderNumber: String,
        transactionId: String,
        amountBdt: Long,
        note: String
    ) {
        viewModelScope.launch {
            val result = repository.submitPaymentRequest(
                buyerName = currentUserName.ifBlank { currentUserEmail },
                file = file,
                method = method,
                senderNumber = senderNumber,
                transactionId = transactionId,
                amountBdt = amountBdt,
                note = note
            )
            result.onSuccess {
                _actionMessage.value =
                    "পেমেন্ট অনুরোধ পাঠানো হয়েছে! মালিক যাচাই করলে ডাউনলোড অপশন ইলিজেবল হবে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "পেমেন্ট অনুরোধ পাঠানো যায়নি।"
            }
        }
    }

    fun approvePayment(request: PaymentRequest) {
        viewModelScope.launch {
            val result = repository.approvePaymentRequest(request)
            result.onSuccess {
                _actionMessage.value = "${request.buyerName}-এর জন্য ডাউনলোড আনলক করা হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "অনুমোদন করা যায়নি।"
            }
        }
    }

    fun rejectPayment(request: PaymentRequest) {
        viewModelScope.launch {
            val result = repository.rejectPaymentRequest(request)
            result.onSuccess {
                _actionMessage.value = "পেমেন্ট অনুরোধ বাতিল করা হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "বাতিল করা যায়নি।"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        this.toUiStateFlow(fallbackMessage)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "NoteVaultVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
