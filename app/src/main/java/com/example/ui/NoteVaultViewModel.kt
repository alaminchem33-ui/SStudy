package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DownloadedFileResult
import com.example.data.NoteVaultRepository
import com.example.data.model.AppMember
import com.example.data.model.FileUnlock
import com.example.data.model.FolderAccent
import com.example.data.model.MemberStatus
import com.example.data.model.NoteFile
import com.example.data.model.NoteFolder
import com.example.data.model.NotePost
import com.example.data.model.PaymentConstants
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
    val currentUserEmail: String,
    val currentUserPhotoUrl: String = ""
) : ViewModel() {

    val isAdmin: Boolean = currentUserEmail.equals(PaymentConstants.ADMIN_EMAIL, ignoreCase = true)

    private val _selectedFolder = MutableStateFlow<ActiveFolderSelection?>(null)
    val selectedFolder: StateFlow<ActiveFolderSelection?> = _selectedFolder.asStateFlow()

    private val _adminFolderForExistingPost = MutableStateFlow<NoteFolder?>(null)
    val adminFolderForExistingPost: StateFlow<NoteFolder?> = _adminFolderForExistingPost.asStateFlow()

    private val _transferState = MutableStateFlow<TransferState>(TransferState.Idle)
    val transferState: StateFlow<TransferState> = _transferState.asStateFlow()

    private val _lastDownloadedFile = MutableStateFlow<DownloadedFileResult?>(null)
    val lastDownloadedFile: StateFlow<DownloadedFileResult?> = _lastDownloadedFile.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val myMembershipState: StateFlow<UiState<AppMember?>> =
        repository.observeMyMembership(currentUserId)
            .toUiState("সদস্য প্রোফাইল লোড করা যায়নি")

    val allMembersState: StateFlow<UiState<List<AppMember>>> =
        if (isAdmin) {
            repository.observeAllMembers()
                .toUiState("সদস্য তালিকা লোড করা যায়নি")
        } else {
            MutableStateFlow<UiState<List<AppMember>>>(UiState.Success(emptyList())).asStateFlow()
        }

    init {
        viewModelScope.launch {
            repository.syncCurrentUserMembership(
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl
            )
        }
    }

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

    val adminFolderFilesState: StateFlow<UiState<List<NoteFile>>> =
        _adminFolderForExistingPost.flatMapLatest { folder ->
            if (folder == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeFilesInFolder(folder.id, currentUserId)
                    .toUiStateFlow("ফোল্ডারের ফাইল লোড করা যায়নি")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    val publishedPostsState: StateFlow<UiState<List<NotePost>>> =
        repository.observePublishedPosts()
            .toUiState("পোস্ট তালিকা লোড করা যায়নি")

    val myUnlocksState: StateFlow<UiState<List<FileUnlock>>> =
        repository.observeMyUnlocks(currentUserId)
            .toUiState("আনলক তথ্য লোড করা যায়নি")

    val incomingPaymentsState: StateFlow<UiState<List<PaymentRequest>>> =
        repository.observeIncomingPayments(currentUserId)
            .toUiState("আগত পেমেন্ট লোড করা যায়নি")

    val myPaymentsState: StateFlow<UiState<List<PaymentRequest>>> =
        repository.observeMyPayments(currentUserId)
            .toUiState("আমার পেমেন্ট লোড করা যায়নি")

    fun toggleMemberStatus(member: AppMember) {
        if (!isAdmin) return
        val currentStatus = MemberStatus.fromRaw(member.status)
        val nextStatus = if (currentStatus == MemberStatus.ACTIVE) {
            MemberStatus.INACTIVE
        } else {
            MemberStatus.ACTIVE
        }
        viewModelScope.launch {
            val result = repository.updateMemberStatus(member, nextStatus)
            result.onSuccess {
                _actionMessage.value = if (nextStatus == MemberStatus.ACTIVE) {
                    "${member.displayName}-কে এক্টিভ করা হয়েছে।"
                } else {
                    "${member.displayName}-কে ইনএক্টিভ করা হয়েছে।"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "সদস্যের স্ট্যাটাস পরিবর্তন করা যায়নি।"
            }
        }
    }

    fun setAdminFolderForExistingPost(folder: NoteFolder?) {
        _adminFolderForExistingPost.value = folder
    }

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
        published: Boolean,
        publishAsPost: Boolean = false,
        postTitle: String = "",
        postMessage: String = ""
    ) {
        if (_transferState.value != TransferState.Idle) return
        val shouldPublishPost = publishAsPost && isAdmin
        val effectivePublished = published || shouldPublishPost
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
                published = effectivePublished,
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
                if (shouldPublishPost) {
                    val resolvedTitle = postTitle.trim().ifBlank {
                        "নতুন নোট: ${uploaded.fileName}"
                    }
                    val postResult = repository.publishNotePost(
                        folder = folder,
                        file = uploaded,
                        title = resolvedTitle,
                        message = postMessage,
                        authorName = currentUserName.ifBlank { currentUserEmail }
                    )
                    postResult.onSuccess {
                        _actionMessage.value =
                            "\"${uploaded.fileName}\" আপলোড হয়েছে এবং পোস্ট হিসেবে প্রকাশিত হয়েছে!"
                    }.onFailure { postErr ->
                        _actionMessage.value =
                            "ফাইল আপলোড হয়েছে, তবে পোস্ট করা যায়নি: ${postErr.message ?: "ত্রুটি"}"
                    }
                } else {
                    _actionMessage.value = "\"${uploaded.fileName}\" সফলভাবে আপলোড হয়েছে।"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফাইল আপলোড ব্যর্থ হয়েছে।"
            }
        }
    }

    fun publishExistingFileAsPost(
        folder: NoteFolder,
        file: NoteFile,
        title: String,
        message: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val result = repository.publishNotePost(
                folder = folder,
                file = file,
                title = title,
                message = message,
                authorName = currentUserName.ifBlank { currentUserEmail }
            )
            result.onSuccess {
                _actionMessage.value = "\"${file.fileName}\" পোস্ট আকারে প্রকাশিত হয়েছে!"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "পোস্ট প্রকাশ করা যায়নি।"
            }
        }
    }

    fun deletePost(post: NotePost) {
        viewModelScope.launch {
            val result = repository.deleteNotePost(post.id)
            result.onSuccess {
                _actionMessage.value = "পোস্ট মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "পোস্ট মুছে ফেলা যায়নি।"
            }
        }
    }

    fun openPostFolder(post: NotePost) {
        val myFolders = (myFoldersState.value as? UiState.Success)?.data.orEmpty()
        val exploreFolders = (exploreFoldersState.value as? UiState.Success)?.data.orEmpty()
        val localFolder = (myFolders + exploreFolders)
            .firstOrNull { it.id == post.folderId }
        if (localFolder != null) {
            openFolder(localFolder, fromMyFolders = localFolder.ownerUid == currentUserId)
            return
        }
        viewModelScope.launch {
            val result = repository.fetchPostTarget(post.folderId, post.fileId)
            result.onSuccess { (folder, _) ->
                openFolder(folder, fromMyFolders = folder.ownerUid == currentUserId)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "পোস্টের ফোল্ডার খোলা যায়নি।"
            }
        }
    }

    fun triggerPostFileAction(
        context: Context,
        post: NotePost,
        unlockedFileIds: Set<String>,
        onRequirePayment: (NoteFile) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.fetchPostTarget(post.folderId, post.fileId)
            result.onSuccess { (_, file) ->
                if (file.ownerUid == currentUserId || unlockedFileIds.contains(file.id)) {
                    downloadFile(context, file)
                } else {
                    onRequirePayment(file)
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "ফাইলের তথ্য পাওয়া যায়নি।"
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
