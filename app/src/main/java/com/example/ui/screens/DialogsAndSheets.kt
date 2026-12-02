package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DownloadedFileResult
import com.example.data.model.FolderAccent
import com.example.data.model.NoteFile
import com.example.data.model.NoteFileType
import com.example.data.model.NoteFolder
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentMethod
import com.example.ui.theme.BkashPink
import com.example.ui.theme.DocBlue
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JpgGreen
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.PdfRed

@Composable
fun CreateEditFolderDialog(
    initialFolder: NoteFolder? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, defaultPriceBdt: Long, accent: FolderAccent, published: Boolean) -> Unit
) {
    var name by remember(initialFolder) { mutableStateOf(initialFolder?.name.orEmpty()) }
    var description by remember(initialFolder) { mutableStateOf(initialFolder?.description.orEmpty()) }
    var priceText by remember(initialFolder) {
        mutableStateOf((initialFolder?.defaultPriceBdt ?: 50L).toString())
    }
    var selectedAccent by remember(initialFolder) {
        mutableStateOf(FolderAccent.fromRaw(initialFolder?.accentKey))
    }
    var published by remember(initialFolder) { mutableStateOf(initialFolder?.published ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialFolder == null) "নতুন নোট ফোল্ডার" else "ফোল্ডার সম্পাদনা",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("ফোল্ডারের নাম (যেমন: HSC Physics)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("বিবরণ (ঐচ্ছিক)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("ডিফল্ট ডাউনলোড মূল্য (৳ টাকা, ন্যূনতম ৳১)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_price_input")
                )

                Text(
                    text = "ফোল্ডারের রঙ",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FolderAccent.entries.forEach { accent ->
                        val color = accentColor(accent)
                        val selected = selectedAccent == accent
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedAccent = accent }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "অন্যদের জন্য প্রকাশ করুন",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "চালু থাকলে অন্যরা ফোল্ডারটি দেখতে ও পেমেন্ট করে ডাউনলোড করতে পারবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it }
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val price = priceText.toLongOrNull() ?: -1L
                    when {
                        cleanName.isEmpty() -> errorText = "ফোল্ডারের নাম লিখুন।"
                        price < 1L || price > 100000L -> errorText = "ডাউনলোডের জন্য কমপক্ষে ৳১ নির্ধারণ করুন।"
                        else -> onConfirm(cleanName, description.trim(), price, selectedAccent, published)
                    }
                },
                modifier = Modifier.testTag("save_folder_button")
            ) {
                Text(if (initialFolder == null) "তৈরি করুন" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun UploadFileDialog(
    folder: NoteFolder,
    isAdmin: Boolean = false,
    defaultPublishAsPost: Boolean = false,
    onDismiss: () -> Unit,
    onUpload: (
        uri: Uri,
        fileName: String,
        priceBdt: Long,
        published: Boolean,
        publishAsPost: Boolean,
        postTitle: String,
        postMessage: String
    ) -> Unit
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var detectedType by remember { mutableStateOf<NoteFileType?>(null) }
    var fileSizeBytes by remember { mutableStateOf(0L) }
    var priceText by remember(folder) {
        mutableStateOf(folder.defaultPriceBdt.coerceAtLeast(50L).toString())
    }
    var published by remember(folder, defaultPublishAsPost) {
        mutableStateOf(folder.published || defaultPublishAsPost)
    }
    var publishAsPost by remember(isAdmin, defaultPublishAsPost) {
        mutableStateOf(isAdmin && defaultPublishAsPost)
    }
    var postTitle by remember { mutableStateOf("") }
    var postMessage by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun handleSelectedUri(uri: Uri?) {
        if (uri == null) return
        val resolver = context.contentResolver
        var queriedName = "note_file"
        var queriedSize = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) queriedName = cursor.getString(nameIdx) ?: "note_file"
                    if (sizeIdx >= 0) queriedSize = cursor.getLong(sizeIdx)
                }
            }
        val mime = resolver.getType(uri)
        val type = NoteFileType.detect(queriedName, mime)
        if (type == null) {
            errorText = "শুধুমাত্র PDF, DOC/DOCX বা JPG/PNG ফাইল নির্বাচন করুন।"
            return
        }
        if (queriedSize > PaymentConstants.MAX_FILE_BYTES) {
            errorText = "ফাইলের সাইজ সর্বোচ্চ ৫ MB হতে পারবে।"
            return
        }
        pickedUri = uri
        fileName = queriedName.take(120)
        if (postTitle.isBlank()) {
            postTitle = "নতুন নোট: ${queriedName.take(90)}"
        }
        detectedType = type
        fileSizeBytes = queriedSize
        errorText = null
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handleSelectedUri(uri) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleSelectedUri(uri) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isAdmin && publishAsPost) "অ্যাডমিন নোট আপলোড ও পোস্ট" else "নোট ফাইল আপলোড",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "আপলোড সম্পূর্ণ ফ্রি • অন্যরা ডাউনলোড করতে চাইলে পেমেন্ট করতে হবে",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF15803D),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Text(
                    text = "ফোল্ডার: ${folder.name} (সর্বোচ্চ ৫ MB)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            documentPicker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "image/jpeg",
                                    "image/png"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_document_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF / DOC")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JPG ছবি")
                    }
                }

                if (pickedUri != null && detectedType != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FileTypeIconBadge(type = detectedType!!)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${detectedType!!.label} ফাইল নির্বাচিত",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (fileSizeBytes > 0) {
                                    Text(
                                        text = formatFileSize(fileSizeBytes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it.take(120) },
                    label = { Text("ফাইলের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("ডাউনলোড ফি (৳ টাকা, ন্যূনতম ৳১)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("পাবলিক শেয়ারিং চালু রাখুন", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = published || publishAsPost,
                        onCheckedChange = {
                            if (!publishAsPost) published = it
                        }
                    )
                }

                if (isAdmin) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "পোস্ট আকারে প্রকাশ করুন",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "চালু থাকলে সব ইউজার পোস্ট দেখতে ও নোটিফিকেশন পাবে।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = publishAsPost,
                                    onCheckedChange = { checked ->
                                        publishAsPost = checked
                                        if (checked) published = true
                                    },
                                    modifier = Modifier.testTag("publish_as_post_switch")
                                )
                            }

                            if (publishAsPost) {
                                OutlinedTextField(
                                    value = postTitle,
                                    onValueChange = { postTitle = it.take(120) },
                                    label = { Text("পোস্টের শিরোনাম") },
                                    placeholder = { Text("যেমন: HSC Physics অধ্যায়-৩ নতুন নোট") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upload_post_title_input")
                                )
                                OutlinedTextField(
                                    value = postMessage,
                                    onValueChange = { postMessage = it.take(500) },
                                    label = { Text("পোস্টের বিবরণ (ঐচ্ছিক)") },
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upload_post_message_input")
                                )
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = pickedUri
                    val cleanName = fileName.trim()
                    val price = priceText.toLongOrNull() ?: -1L
                    when {
                        uri == null -> errorText = "প্রথমে একটি PDF, DOC বা JPG ফাইল নির্বাচন করুন।"
                        cleanName.isEmpty() -> errorText = "ফাইলের নাম লিখুন।"
                        price < 1L || price > 100000L -> errorText = "ডাউনলোডের জন্য কমপক্ষে ৳১ নির্ধারণ করুন।"
                        else -> onUpload(
                            uri,
                            cleanName,
                            price,
                            published || publishAsPost,
                            publishAsPost,
                            postTitle.trim(),
                            postMessage.trim()
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_upload_button")
            ) {
                Text(if (isAdmin && publishAsPost) "আপলোড ও পোস্ট করুন" else "ফ্রি আপলোড করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun PaymentCheckoutDialog(
    file: NoteFile,
    isOwnerPreview: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (method: PaymentMethod, senderNumber: String, transactionId: String, amountBdt: Long, note: String) -> Unit
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf(PaymentMethod.BKASH) }
    var senderNumber by remember { mutableStateOf("") }
    var transactionId by remember { mutableStateOf("") }
    var amountText by remember(file) { mutableStateOf(file.priceBdt.coerceAtLeast(1L).toString()) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "পেমেন্ট করে ডাউনলোড আনলক করুন",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = file.fileName,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "নির্ধারিত মূল্য: ৳${file.priceBdt}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "নিচের যেকোনো একটি নাম্বারে Send Money করে TrxID সাবমিট করুন। মালিক যাচাই করলেই ডাউনলোড বাটন চালু হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Official bKash & Nagad number cards with Copy
                PaymentNumberRow(
                    title = "বিকাশ (bKash Personal)",
                    number = PaymentConstants.BKASH_NUMBER,
                    accent = BkashPink,
                    selected = selectedMethod == PaymentMethod.BKASH,
                    onSelect = { selectedMethod = PaymentMethod.BKASH },
                    onCopy = { copyToClipboard(context, "bKash Number", PaymentConstants.BKASH_NUMBER) }
                )
                PaymentNumberRow(
                    title = "নগদ (Nagad Personal)",
                    number = PaymentConstants.NAGAD_NUMBER,
                    accent = NagadOrange,
                    selected = selectedMethod == PaymentMethod.NAGAD,
                    onSelect = { selectedMethod = PaymentMethod.NAGAD },
                    onCopy = { copyToClipboard(context, "Nagad Number", PaymentConstants.NAGAD_NUMBER) }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedMethod == PaymentMethod.BKASH,
                        onClick = { selectedMethod = PaymentMethod.BKASH },
                        label = { Text("bKash (${PaymentConstants.BKASH_NUMBER})") }
                    )
                    FilterChip(
                        selected = selectedMethod == PaymentMethod.NAGAD,
                        onClick = { selectedMethod = PaymentMethod.NAGAD },
                        label = { Text("Nagad (${PaymentConstants.NAGAD_NUMBER})") }
                    )
                }

                OutlinedTextField(
                    value = senderNumber,
                    onValueChange = { senderNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) },
                    label = { Text("আপনার মোবাইল নম্বর (যে নম্বর থেকে পাঠিয়েছেন)") },
                    placeholder = { Text("01XXXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_sender_input")
                )

                OutlinedTextField(
                    value = transactionId,
                    onValueChange = { transactionId = it.trim().take(40) },
                    label = { Text("Transaction ID (TrxID)") },
                    placeholder = { Text("যেমন: BGH7X92K1M") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_trx_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("প্রেরিত টাকার পরিমাণ (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("মন্তব্য (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isOwnerPreview) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ক্রেতা প্রিভিউ মোড: অন্য কোনো Google অ্যাকাউন্ট দিয়ে লগইন করলে ব্যবহারকারী এখানে TrxID দিয়ে পেমেন্ট জমা দিলে ডাউনলোড আনলক অনুরোধ আপনার কাছে আসবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            if (!isOwnerPreview) {
                Button(
                    onClick = {
                        val cleanSender = senderNumber.trim()
                        val cleanTrx = transactionId.trim()
                        val amount = amountText.toLongOrNull() ?: 0L
                        when {
                            cleanSender.length < 10 -> errorText = "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন।"
                            cleanTrx.length < 4 || !cleanTrx.matches(Regex("^[a-zA-Z0-9_\\-]+$")) ->
                                errorText = "সঠিক Transaction ID লিখুন (অক্ষর ও সংখ্যা)।"
                            amount < file.priceBdt -> errorText = "কমপক্ষে ৳${file.priceBdt} পেমেন্ট করতে হবে।"
                            else -> onSubmit(selectedMethod, cleanSender, cleanTrx, amount, note.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedMethod == PaymentMethod.BKASH) BkashPink else NagadOrange
                    ),
                    modifier = Modifier.testTag("submit_payment_button")
                ) {
                    Text("পেমেন্ট জমা দিন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isOwnerPreview) "বন্ধ করুন" else "বাতিল")
            }
        }
    )
}

@Composable
fun DownloadedFileReadyDialog(
    result: DownloadedFileResult,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(result) {
        if (result.mimeType.startsWith("image/")) {
            BitmapFactory.decodeByteArray(result.rawBytes, 0, result.rawBytes.size)
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text("ডাউনলোড সম্পন্ন", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = result.fileName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "সংরক্ষিত হয়েছে: ${result.savedLocationLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = result.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(result.contentUri, result.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "ফাইল খুলুন"))
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            "এই ফাইলটি খোলার অ্যাপ ডিভাইসে পাওয়া যায়নি। Downloads/NoteVault থেকে দেখুন।",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                modifier = Modifier.testTag("open_downloaded_file_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ফাইল খুলুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}

@Composable
fun PaymentNumberRow(
    title: String,
    number: String,
    accent: Color,
    selected: Boolean,
    onSelect: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(
        onClick = onSelect,
        color = accent.copy(alpha = if (selected) 0.12f else 0.05f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else accent.copy(alpha = 0.25f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "$title কপি করুন",
                    tint = accent
                )
            }
        }
    }
}

@Composable
fun FileTypeIconBadge(type: NoteFileType, modifier: Modifier = Modifier) {
    val (bg, tint, icon) = when (type) {
        NoteFileType.PDF -> Triple(Color(0xFFFEE2E2), PdfRed, Icons.Rounded.PictureAsPdf)
        NoteFileType.DOC -> Triple(Color(0xFFDBEAFE), DocBlue, Icons.Rounded.Description)
        NoteFileType.JPG -> Triple(Color(0xFFD1FAE5), JpgGreen, Icons.Rounded.Image)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.size(46.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = type.label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

fun accentColor(accent: FolderAccent): Color = when (accent) {
    FolderAccent.TEAL -> Color(0xFF0A5751)
    FolderAccent.AMBER -> Color(0xFFB45309)
    FolderAccent.INDIGO -> Color(0xFF3730A3)
    FolderAccent.ROSE -> Color(0xFFBE123C)
    FolderAccent.FOREST -> Color(0xFF166534)
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${(bytes / 1024.0).let { String.format("%.1f", it) }} KB"
        else -> "${(bytes / (1024.0 * 1024.0)).let { String.format("%.2f", it) }} MB"
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$text কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
}
