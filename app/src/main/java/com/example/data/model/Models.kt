package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object PaymentConstants {
    const val ADMIN_EMAIL = "alaminislam270@gmail.com"
    const val BKASH_NUMBER = "01521313933"
    const val NAGAD_NUMBER = "01730471248"
    const val MAX_FILE_BYTES = 5 * 1024 * 1024 // 5 MB
    const val CHUNK_RAW_BYTES = 380 * 1024 // ~380 KB raw -> ~507 KB Base64 (< 1 MiB limit)
}

enum class NoteFileType(val label: String, val extension: String) {
    PDF("PDF", "pdf"),
    DOC("DOC", "docx"),
    JPG("JPG", "jpg");

    companion object {
        fun fromRaw(raw: String?): NoteFileType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PDF

        fun detect(fileName: String, mimeType: String?): NoteFileType? {
            val lowerName = fileName.lowercase()
            val lowerMime = mimeType.orEmpty().lowercase()
            return when {
                lowerMime == "application/pdf" || lowerName.endsWith(".pdf") -> PDF
                lowerMime == "application/msword" ||
                    lowerMime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                    lowerName.endsWith(".doc") ||
                    lowerName.endsWith(".docx") -> DOC
                lowerMime.startsWith("image/") ||
                    lowerName.endsWith(".jpg") ||
                    lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".png") -> JPG
                else -> null
            }
        }
    }
}

enum class PaymentMethod(val displayName: String, val receiverNumber: String) {
    BKASH("বিকাশ (bKash)", PaymentConstants.BKASH_NUMBER),
    NAGAD("নগদ (Nagad)", PaymentConstants.NAGAD_NUMBER);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BKASH
    }
}

enum class PaymentStatus(val displayName: String) {
    PENDING("যাচাই পেন্ডিং"),
    APPROVED("অনুমোদিত"),
    REJECTED("বাতিল");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class FolderAccent(val displayName: String) {
    TEAL("পান্না সবুজ"),
    AMBER("সোনালি"),
    INDIGO("নীল"),
    ROSE("গোলাপি"),
    FOREST("গাঢ় সবুজ");

    companion object {
        fun fromRaw(raw: String?): FolderAccent =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEAL
    }
}

@Keep
@IgnoreExtraProperties
data class NoteFolder(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val name: String = "",
    val description: String = "",
    val defaultPriceBdt: Long = 0L,
    val accentKey: String = FolderAccent.TEAL.name,
    val fileCount: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteFile(
    @DocumentId val id: String = "",
    val folderId: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val fileName: String = "",
    val fileType: String = NoteFileType.PDF.name,
    val mimeType: String = "application/pdf",
    val sizeBytes: Long = 0L,
    val chunkCount: Long = 0L,
    val priceBdt: Long = 0L,
    val published: Boolean = true,
    val downloadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val buyerUid: String = "",
    val buyerName: String = "",
    val ownerUid: String = "",
    val folderId: String = "",
    val fileId: String = "",
    val fileName: String = "",
    val method: String = PaymentMethod.BKASH.name,
    val receiverNumber: String = PaymentConstants.BKASH_NUMBER,
    val senderNumber: String = "",
    val transactionId: String = "",
    val amountBdt: Long = 0L,
    val status: String = PaymentStatus.PENDING.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FileUnlock(
    @DocumentId val id: String = "",
    val buyerUid: String = "",
    val ownerUid: String = "",
    val fileId: String = "",
    val folderId: String = "",
    val paymentRequestId: String = "",
    val amountBdt: Long = 0L,
    val method: String = PaymentMethod.BKASH.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotePost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val message: String = "",
    val folderId: String = "",
    val folderName: String = "",
    val fileId: String = "",
    val fileName: String = "",
    val fileType: String = NoteFileType.PDF.name,
    val priceBdt: Long = 50L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class MemberStatus(val displayName: String) {
    ACTIVE("এক্টিভ"),
    INACTIVE("ইনএক্টিভ");

    companion object {
        fun fromRaw(raw: String?): MemberStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class AppMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val status: String = MemberStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

