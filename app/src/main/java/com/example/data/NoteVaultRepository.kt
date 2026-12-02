package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.model.AppMember
import com.example.data.model.FolderAccent
import com.example.data.model.FileUnlock
import com.example.data.model.MemberStatus
import com.example.data.model.NoteFile
import com.example.data.model.NoteFileType
import com.example.data.model.NoteFolder
import com.example.data.model.NotePost
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRequest
import com.example.data.model.PaymentStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class DownloadedFileResult(
    val fileName: String,
    val mimeType: String,
    val savedLocationLabel: String,
    val contentUri: Uri,
    val rawBytes: ByteArray
)

class NoteVaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google সাইন ইন ছাড়া ডেটাবেজ অ্যাক্সেস করা যাবে না।")
    }

    fun observeMyFolders(uid: String): Flow<List<NoteFolder>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "folders"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeExploreFolders(): Flow<List<NoteFolder>> = flow {
        val uid = requireUserId()
        val path = "folders"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeFilesInFolder(folderId: String, ownerUidFilter: String?): Flow<List<NoteFile>> = flow {
        val uid = requireUserId()
        val path = "noteFiles"
        val query = if (ownerUidFilter != null) {
            db.collection(path)
                .whereEqualTo("folderId", folderId)
                .whereEqualTo("ownerUid", ownerUidFilter)
        } else {
            db.collection(path)
                .whereEqualTo("folderId", folderId)
                .whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteFile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "$path/$folderId", uid)
                    throw error
                }
        )
    }

    fun observeMyUnlocks(uid: String): Flow<List<FileUnlock>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "unlocks"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FileUnlock::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeIncomingPayments(uid: String): Flow<List<PaymentRequest>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "paymentRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyPayments(uid: String): Flow<List<PaymentRequest>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "paymentRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyMembership(uid: String): Flow<AppMember?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "members/$uid"
        emitAll(
            db.collection("members")
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppMember::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAllMembers(): Flow<List<AppMember>> = flow {
        val uid = requireUserId()
        val path = "members"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastLoginAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun syncCurrentUserMembership(
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> {
        var docPath = "members"
        return try {
            val uid = requireUserId()
            val ref = db.collection("members").document(uid)
            docPath = ref.path
            val cleanName = displayName.trim()
                .ifBlank { email.substringBefore("@").ifBlank { "Member" } }
                .take(80)
            val cleanEmail = email.trim().take(160)
            val cleanPhoto = photoUrl.trim().take(500)

            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "photoUrl" to cleanPhoto,
                        "status" to MemberStatus.ACTIVE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "photoUrl" to cleanPhoto,
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatus(
        member: AppMember,
        newStatus: MemberStatus
    ): Result<Unit> {
        val docPath = "members/${member.uid}"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            require(email.equals(PaymentConstants.ADMIN_EMAIL, ignoreCase = true)) {
                "শুধুমাত্র অ্যাডমিন সদস্যদের স্ট্যাটাস পরিবর্তন করতে পারবেন।"
            }
            require(member.uid != uid) { "অ্যাডমিন নিজের অ্যাকাউন্ট ইনএক্টিভ করতে পারবেন না।" }

            db.collection("members").document(member.uid).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observePublishedPosts(): Flow<List<NotePost>> = flow {
        val uid = requireUserId()
        val path = "notePosts"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NotePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun publishNotePost(
        folder: NoteFolder,
        file: NoteFile,
        title: String,
        message: String,
        authorName: String
    ): Result<String> {
        var docPath = "notePosts"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            require(email.equals(PaymentConstants.ADMIN_EMAIL, ignoreCase = true)) {
                "শুধুমাত্র অ্যাডমিন (${PaymentConstants.ADMIN_EMAIL}) নতুন পোস্ট প্রকাশ করতে পারবেন।"
            }
            require(file.ownerUid == uid) { "শুধুমাত্র নিজের আপলোড করা ফাইল পোস্ট করা যাবে।" }
            require(file.priceBdt in 1L..100000L) {
                "ডাউনলোড মূল্য কমপক্ষে ৳১ থেকে ১,০০,০০০ টাকার মধ্যে হতে হবে।"
            }

            val cleanTitle = title.trim().ifBlank { "${file.fileName} — নতুন নোট" }.take(120)
            val cleanMessage = message.trim().take(500)
            val cleanFolderName = folder.name.trim().ifBlank { "Notes" }.take(80)
            val cleanAuthorName = authorName.trim().ifBlank { "Admin" }.take(80)
            val cleanFileName = file.fileName.trim().ifBlank { "note_file" }.take(120)
            val fileType = NoteFileType.fromRaw(file.fileType).name

            // Ensure the file and folder are published so buyers can access & unlock them
            if (!folder.published) {
                db.collection("folders").document(folder.id).update(
                    mapOf("published" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            if (!file.published) {
                db.collection("noteFiles").document(file.id).update(
                    mapOf("published" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }

            val docRef = db.collection("notePosts").document()
            docPath = docRef.path
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to cleanAuthorName,
                "title" to cleanTitle,
                "message" to cleanMessage,
                "folderId" to folder.id,
                "folderName" to cleanFolderName,
                "fileId" to file.id,
                "fileName" to cleanFileName,
                "fileType" to fileType,
                "priceBdt" to file.priceBdt,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotePost(postId: String): Result<Unit> {
        val docPath = "notePosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID required" }
            db.collection("notePosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPostTarget(folderId: String, fileId: String): Result<Pair<NoteFolder, NoteFile>> {
        val docPath = "noteFiles/$fileId"
        return try {
            requireUserId()
            val folderSnap = db.collection("folders").document(folderId).get().await()
            val folder = folderSnap.toObject(
                NoteFolder::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("পোস্টের ফোল্ডারটি আর পাওয়া যাচ্ছে না।")

            val fileSnap = db.collection("noteFiles").document(fileId).get().await()
            val file = fileSnap.toObject(
                NoteFile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("পোস্টের ফাইলটি আর পাওয়া যাচ্ছে না।")

            Result.success(folder to file)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun createFolder(
        ownerName: String,
        name: String,
        description: String,
        defaultPriceBdt: Long,
        accent: FolderAccent,
        published: Boolean
    ): Result<String> {
        var docPath = "folders"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "ফোল্ডারের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
            val cleanDesc = description.trim().take(300)
            require(defaultPriceBdt in 1L..100000L) { "ডাউনলোড মূল্য কমপক্ষে ১ টাকা থেকে ১,০০,০০০ টাকার মধ্যে হতে হবে।" }
            val cleanOwnerName = ownerName.trim().ifBlank { "Note Creator" }.take(80)

            val docRef = db.collection("folders").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to cleanOwnerName,
                "name" to cleanName,
                "description" to cleanDesc,
                "defaultPriceBdt" to defaultPriceBdt,
                "accentKey" to accent.name,
                "fileCount" to 0L,
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFolder(
        folderId: String,
        name: String,
        description: String,
        defaultPriceBdt: Long,
        accent: FolderAccent,
        published: Boolean
    ): Result<Unit> {
        val docPath = "folders/$folderId"
        return try {
            requireUserId()
            require(folderId.isNotBlank()) { "Folder ID required" }
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "ফোল্ডারের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
            val cleanDesc = description.trim().take(300)
            require(defaultPriceBdt in 1L..100000L) { "ডাউনলোড মূল্য কমপক্ষে ১ টাকা থেকে ১,০০,০০০ টাকার মধ্যে হতে হবে।" }

            db.collection("folders").document(folderId).update(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "defaultPriceBdt" to defaultPriceBdt,
                    "accentKey" to accent.name,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        val docPath = "folders/$folderId"
        return try {
            val uid = requireUserId()
            val filesSnapshot = db.collection("noteFiles")
                .whereEqualTo("folderId", folderId)
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()
            for (fileDoc in filesSnapshot.documents) {
                val chunkSnapshot = fileDoc.reference.collection("chunks")
                    .whereEqualTo("ownerUid", uid)
                    .get()
                    .await()
                for (chunkDoc in chunkSnapshot.documents) {
                    chunkDoc.reference.delete().await()
                }
                fileDoc.reference.delete().await()
            }
            db.collection("folders").document(folderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadNoteFile(
        context: Context,
        folder: NoteFolder,
        fileUri: Uri,
        customFileName: String,
        priceBdt: Long,
        published: Boolean,
        ownerName: String,
        onProgress: (Float) -> Unit
    ): Result<NoteFile> {
        var docPath = "noteFiles"
        return try {
            val uid = requireUserId()
            require(folder.ownerUid == uid) { "শুধুমাত্র ফোল্ডারের মালিক ফাইল আপলোড করতে পারবেন।" }
            require(priceBdt in 1L..100000L) { "ডাউনলোড মূল্য কমপক্ষে ১ টাকা থেকে ১,০০,০০০ টাকার মধ্যে হতে হবে।" }

            val resolved = withContext(Dispatchers.IO) {
                val resolver = context.contentResolver
                val queriedName = resolver.query(fileUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) cursor.getString(idx) else null
                        } else null
                    }
                val mimeType = resolver.getType(fileUri).orEmpty()
                val baseName = customFileName.trim().ifBlank { queriedName ?: "note_file" }.take(120)
                val detectedType = NoteFileType.detect(queriedName ?: baseName, mimeType)
                    ?: throw IllegalArgumentException("শুধুমাত্র PDF, DOC/DOCX অথবা JPG/PNG ফাইল আপলোড করা যাবে।")

                val bytes = resolver.openInputStream(fileUri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("ফাইলটি পড়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
                if (bytes.isEmpty()) {
                    throw IllegalArgumentException("খালি ফাইল আপলোড করা যাবে না।")
                }
                if (bytes.size > PaymentConstants.MAX_FILE_BYTES) {
                    throw IllegalArgumentException("ফাইলের সাইজ সর্বোচ্চ ৫ MB হতে পারবে।")
                }
                val finalMime = mimeType.ifBlank {
                    when (detectedType) {
                        NoteFileType.PDF -> "application/pdf"
                        NoteFileType.DOC -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        NoteFileType.JPG -> "image/jpeg"
                    }
                }.take(120)
                Triple(baseName, detectedType, Pair(finalMime, bytes))
            }

            val finalName = resolved.first
            val fileType = resolved.second
            val finalMime = resolved.third.first
            val bytes = resolved.third.second

            val chunkSize = PaymentConstants.CHUNK_RAW_BYTES
            val totalChunks = ((bytes.size + chunkSize - 1) / chunkSize).coerceIn(1, 15)

            val fileDocRef = db.collection("noteFiles").document()
            docPath = fileDocRef.path
            val cleanOwnerName = ownerName.trim().ifBlank { "Note Creator" }.take(80)

            val filePayload = mapOf(
                "folderId" to folder.id,
                "ownerUid" to uid,
                "ownerName" to cleanOwnerName,
                "fileName" to finalName,
                "fileType" to fileType.name,
                "mimeType" to finalMime,
                "sizeBytes" to bytes.size.toLong(),
                "chunkCount" to totalChunks.toLong(),
                "priceBdt" to priceBdt,
                "published" to published,
                "downloadCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fileDocRef.set(filePayload).await()
            onProgress(0.15f)

            for (index in 0 until totalChunks) {
                val start = index * chunkSize
                val end = minOf(start + chunkSize, bytes.size)
                val slice = bytes.copyOfRange(start, end)
                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                val chunkPayload = mapOf(
                    "fileId" to fileDocRef.id,
                    "ownerUid" to uid,
                    "chunkIndex" to index.toLong(),
                    "dataBase64" to b64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                fileDocRef.collection("chunks").document(index.toString()).set(chunkPayload).await()
                onProgress(0.15f + 0.75f * ((index + 1).toFloat() / totalChunks.toFloat()))
            }

            db.collection("folders").document(folder.id).update(
                mapOf(
                    "fileCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            onProgress(1.0f)

            val createdFile = fileDocRef.get().await()
                .toObject(NoteFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: NoteFile(
                    id = fileDocRef.id,
                    folderId = folder.id,
                    ownerUid = uid,
                    ownerName = cleanOwnerName,
                    fileName = finalName,
                    fileType = fileType.name,
                    mimeType = finalMime,
                    sizeBytes = bytes.size.toLong(),
                    chunkCount = totalChunks.toLong(),
                    priceBdt = priceBdt,
                    published = published,
                    downloadCount = 0L
                )
            Result.success(createdFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNoteFile(file: NoteFile): Result<Unit> {
        val docPath = "noteFiles/${file.id}"
        return try {
            val uid = requireUserId()
            val fileRef = db.collection("noteFiles").document(file.id)
            val chunkSnapshot = fileRef.collection("chunks")
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()
            for (chunkDoc in chunkSnapshot.documents) {
                chunkDoc.reference.delete().await()
            }
            fileRef.delete().await()
            db.collection("folders").document(file.folderId).update(
                mapOf(
                    "fileCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun downloadNoteFile(
        context: Context,
        file: NoteFile,
        onProgress: (Float) -> Unit
    ): Result<DownloadedFileResult> {
        val docPath = "noteFiles/${file.id}/chunks"
        return try {
            requireUserId()
            val count = file.chunkCount.toInt().coerceAtLeast(1)
            val chunkBytesList = ArrayList<ByteArray>(count)
            for (index in 0 until count) {
                val snap = db.collection("noteFiles")
                    .document(file.id)
                    .collection("chunks")
                    .document(index.toString())
                    .get()
                    .await()
                if (!snap.exists()) {
                    throw IllegalStateException("ফাইলের অংশ #$index পাওয়া যায়নি।")
                }
                val b64 = snap.getString("dataBase64")
                    ?: throw IllegalStateException("ফাইলের ডেটা পাওয়া যায়নি।")
                chunkBytesList.add(Base64.decode(b64, Base64.DEFAULT))
                onProgress((index + 1).toFloat() / count.toFloat() * 0.85f)
            }

            val totalSize = chunkBytesList.sumOf { it.size }
            val assembled = ByteArray(totalSize)
            var cursor = 0
            for (part in chunkBytesList) {
                System.arraycopy(part, 0, assembled, cursor, part.size)
                cursor += part.size
            }

            val result = withContext(Dispatchers.IO) {
                val safeFileName = ensureExtension(file.fileName, NoteFileType.fromRaw(file.fileType))
                val cacheDir = File(context.cacheDir, "downloads").apply { mkdirs() }
                val cachedFile = File(cacheDir, safeFileName)
                FileOutputStream(cachedFile).use { it.write(assembled) }

                val providerUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cachedFile
                )

                var savedLabel = "App Cache (${safeFileName})"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeFileName)
                        put(MediaStore.Downloads.MIME_TYPE, file.mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NoteVault")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val mediaUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (mediaUri != null) {
                        resolver.openOutputStream(mediaUri)?.use { out ->
                            out.write(assembled)
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(mediaUri, values, null, null)
                        savedLabel = "Downloads/NoteVault/$safeFileName"
                    }
                }
                DownloadedFileResult(
                    fileName = safeFileName,
                    mimeType = file.mimeType,
                    savedLocationLabel = savedLabel,
                    contentUri = providerUri,
                    rawBytes = assembled
                )
            }

            // Best-effort download counter increment
            try {
                db.collection("noteFiles").document(file.id).update(
                    mapOf(
                        "downloadCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal if counter increment fails
            }

            onProgress(1.0f)
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPaymentRequest(
        buyerName: String,
        file: NoteFile,
        method: PaymentMethod,
        senderNumber: String,
        transactionId: String,
        amountBdt: Long,
        note: String
    ): Result<Unit> {
        var docPath = "paymentRequests"
        return try {
            val uid = requireUserId()
            require(file.ownerUid != uid) { "নিজের ফাইলের জন্য পেমেন্ট করার প্রয়োজন নেই।" }
            val cleanSender = senderNumber.trim()
            require(cleanSender.length in 10..16 && cleanSender.matches(Regex("^[0-9+\\- ]+$"))) {
                "সঠিক মোবাইল নম্বর দিন (যেমন: 01XXXXXXXXX)।"
            }
            val cleanTrx = transactionId.trim()
            require(cleanTrx.length in 4..40 && cleanTrx.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "সঠিক Transaction ID (TrxID) লিখুন।"
            }
            require(amountBdt >= file.priceBdt && amountBdt in 1L..100000L) {
                "ন্যূনতম ৳${file.priceBdt} পেমেন্ট করতে হবে।"
            }

            val docRef = db.collection("paymentRequests").document()
            docPath = docRef.path
            val payload = mapOf(
                "buyerUid" to uid,
                "buyerName" to buyerName.trim().ifBlank { "Student" }.take(80),
                "ownerUid" to file.ownerUid,
                "folderId" to file.folderId,
                "fileId" to file.id,
                "fileName" to file.fileName.take(120),
                "method" to method.name,
                "receiverNumber" to method.receiverNumber,
                "senderNumber" to cleanSender,
                "transactionId" to cleanTrx,
                "amountBdt" to amountBdt,
                "status" to PaymentStatus.PENDING.name,
                "note" to note.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentRequest(
        request: PaymentRequest,
        ownerNote: String = "পেমেন্ট যাচাই সম্পন্ন"
    ): Result<Unit> {
        val docPath = "paymentRequests/${request.id}"
        return try {
            val uid = requireUserId()
            require(request.ownerUid == uid) { "শুধুমাত্র নোটের মালিক পেমেন্ট অনুমোদন করতে পারবেন।" }
            require(request.status == PaymentStatus.PENDING.name) { "এই পেমেন্টটি ইতিমধ্যে প্রক্রিয়াকরণ হয়েছে।" }

            val requestRef = db.collection("paymentRequests").document(request.id)
            val unlockRef = db.collection("unlocks").document("${request.buyerUid}_${request.fileId}")
            val cleanNote = ownerNote.trim().take(200)

            db.runBatch { batch ->
                batch.update(
                    requestRef,
                    mapOf(
                        "status" to PaymentStatus.APPROVED.name,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    unlockRef,
                    mapOf(
                        "buyerUid" to request.buyerUid,
                        "ownerUid" to uid,
                        "fileId" to request.fileId,
                        "folderId" to request.folderId,
                        "paymentRequestId" to request.id,
                        "amountBdt" to request.amountBdt,
                        "method" to request.method,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        request: PaymentRequest,
        reason: String = "Transaction ID পাওয়া যায়নি"
    ): Result<Unit> {
        val docPath = "paymentRequests/${request.id}"
        return try {
            val uid = requireUserId()
            require(request.ownerUid == uid) { "শুধুমাত্র নোটের মালিক পেমেন্ট বাতিল করতে পারবেন।" }
            require(request.status == PaymentStatus.PENDING.name) { "এই পেমেন্টটি ইতিমধ্যে প্রক্রিয়াকরণ হয়েছে।" }

            db.collection("paymentRequests").document(request.id).update(
                mapOf(
                    "status" to PaymentStatus.REJECTED.name,
                    "note" to reason.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        listeningUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == listeningUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun ensureExtension(name: String, type: NoteFileType): String {
        val trimmed = name.trim().replace(Regex("[^a-zA-Z0-9._\\-\\s]"), "_")
        val lower = trimmed.lowercase()
        return when (type) {
            NoteFileType.PDF -> if (lower.endsWith(".pdf")) trimmed else "$trimmed.pdf"
            NoteFileType.DOC -> if (lower.endsWith(".doc") || lower.endsWith(".docx")) trimmed else "$trimmed.docx"
            NoteFileType.JPG -> if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")) trimmed else "$trimmed.jpg"
        }
    }
}
