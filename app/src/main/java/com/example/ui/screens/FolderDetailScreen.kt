package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FolderAccent
import com.example.data.model.NoteFile
import com.example.data.model.NoteFileType
import com.example.data.model.NoteFolder
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentRequest
import com.example.data.model.PaymentStatus
import com.example.ui.TransferState
import com.example.ui.UiState
import com.example.ui.theme.BkashPink
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg

@Composable
fun FolderDetailScreen(
    folder: NoteFolder,
    currentUserId: String,
    filesState: UiState<List<NoteFile>>,
    unlockedFileIds: Set<String>,
    myPayments: List<PaymentRequest>,
    transferState: TransferState,
    onBack: () -> Unit,
    onUploadClick: () -> Unit,
    onEditFolderClick: () -> Unit,
    onDeleteFolderClick: () -> Unit,
    onDownloadFile: (NoteFile) -> Unit,
    onPayForFile: (NoteFile) -> Unit,
    onDeleteFile: (NoteFile) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val isOwner = folder.ownerUid == currentUserId
    var buyerPreviewMode by remember { mutableStateOf(false) }
    var selectedTypeFilter by remember { mutableStateOf<NoteFileType?>(null) }
    var filePendingDelete by remember { mutableStateOf<NoteFile?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf(false) }

    val accent = accentColor(FolderAccent.fromRaw(folder.accentKey))

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("folder_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "ফিরে যান"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isOwner) "আপনার ফোল্ডার" else "প্রস্তুতকারক: ${folder.ownerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isOwner) {
                        Row {
                            IconButton(onClick = onEditFolderClick) {
                                Icon(Icons.Rounded.Edit, contentDescription = "ফোল্ডার সম্পাদনা")
                            }
                            IconButton(onClick = { confirmDeleteFolder = true }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "ফোল্ডার মুছুন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Folder Hero Banner Card with Upload button for owner or payment info for buyers
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = accent),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (folder.description.isNotBlank()) {
                            Text(
                                text = folder.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "আপলোড ফ্রি • ডাউনলোড ফি: ৳${folder.defaultPriceBdt}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "PDF • DOC • JPG",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (isOwner) {
                            Button(
                                onClick = onUploadClick,
                                enabled = transferState == TransferState.Idle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = accent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("folder_upload_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ফ্রি আপলোড: PDF, DOC বা JPG নোট",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            FilterChip(
                                selected = buyerPreviewMode,
                                onClick = { buyerPreviewMode = !buyerPreviewMode },
                                label = {
                                    Text(
                                        text = if (buyerPreviewMode)
                                            "ক্রেতা ভিউ চালু (পেমেন্ট লক প্রিভিউ)"
                                        else
                                            "অন্যরা কীভাবে দেখবে (পেমেন্ট লক প্রিভিউ)",
                                        color = if (buyerPreviewMode) MaterialTheme.colorScheme.onSecondaryContainer else Color.White
                                    )
                                }
                            )
                        } else {
                            Text(
                                text = "পেইড ফাইল ডাউনলোড করতে বিকাশ (${PaymentConstants.BKASH_NUMBER}) বা নগদ (${PaymentConstants.NAGAD_NUMBER})-এ পেমেন্ট করে TrxID দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // File type filter row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("সব ফাইল") }
                        )
                    }
                    items(NoteFileType.entries) { type ->
                        FilterChip(
                            selected = selectedTypeFilter == type,
                            onClick = {
                                selectedTypeFilter = if (selectedTypeFilter == type) null else type
                            },
                            label = { Text(type.label) }
                        )
                    }
                }
            }

            when (filesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                text = filesState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val filteredFiles = filesState.data.filter { file ->
                        selectedTypeFilter == null || NoteFileType.fromRaw(file.fileType) == selectedTypeFilter
                    }
                    if (filteredFiles.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_empty_folder),
                                        contentDescription = "খালি ফোল্ডার",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(160.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                    Text(
                                        text = "এই ফোল্ডারে এখনো কোনো নোট নেই",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (isOwner) {
                                        Text(
                                            text = "উপরের আপলোড বাটনে ট্যাপ করে PDF, DOC বা JPG ফাইল যোগ করুন।",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredFiles, key = { it.id }) { file ->
                            val isFileOwner = file.ownerUid == currentUserId
                            val showAsBuyer = !isFileOwner || buyerPreviewMode
                            val isUnlocked = !showAsBuyer || unlockedFileIds.contains(file.id)
                            val latestPayment = myPayments.firstOrNull { it.fileId == file.id }
                            val isPending = !isUnlocked && latestPayment?.status == PaymentStatus.PENDING.name

                            NoteFileCard(
                                file = file,
                                isOwner = isFileOwner && !buyerPreviewMode,
                                isUnlocked = isUnlocked,
                                isPendingPayment = isPending,
                                isTransferBusy = transferState != TransferState.Idle,
                                onDownload = { onDownloadFile(file) },
                                onPayToUnlock = { onPayForFile(file) },
                                onDelete = { filePendingDelete = file }
                            )
                        }
                    }
                }
            }
        }
    }

    if (filePendingDelete != null) {
        val target = filePendingDelete!!
        AlertDialog(
            onDismissRequest = { filePendingDelete = null },
            title = { Text("ফাইল মুছে ফেলবেন?") },
            text = { Text("\"${target.fileName}\" স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFile(target)
                        filePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { filePendingDelete = null }) { Text("না") }
            }
        )
    }

    if (confirmDeleteFolder) {
        AlertDialog(
            onDismissRequest = { confirmDeleteFolder = false },
            title = { Text("পুরো ফোল্ডার মুছবেন?") },
            text = { Text("\"${folder.name}\" এবং এর ভেতরের সব ফাইল মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteFolder = false
                        onDeleteFolderClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFolder = false }) { Text("না") }
            }
        )
    }
}

@Composable
private fun NoteFileCard(
    file: NoteFile,
    isOwner: Boolean,
    isUnlocked: Boolean,
    isPendingPayment: Boolean,
    isTransferBusy: Boolean,
    onDownload: () -> Unit,
    onPayToUnlock: () -> Unit,
    onDelete: () -> Unit
) {
    val fileType = NoteFileType.fromRaw(file.fileType)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FileTypeIconBadge(type = fileType)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${fileType.label} • ${formatFileSize(file.sizeBytes)} • ডাউনলোড: ${file.downloadCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isOwner) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "ফাইল মুছুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = if (file.priceBdt == 0L) "ফ্রি" else "৳${file.priceBdt}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    val (pillBg, pillFg, pillLabel) = when {
                        isOwner -> Triple(StatusApprovedBg, StatusApproved, "আপনার নোট")
                        isUnlocked -> Triple(StatusApprovedBg, StatusApproved, "ডাউনলোড ইলিজেবল")
                        isPendingPayment -> Triple(StatusPendingBg, StatusPending, "যাচাই পেন্ডিং")
                        else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "লক করা")
                    }
                    Surface(color = pillBg, shape = RoundedCornerShape(50.dp)) {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isUnlocked) {
                Button(
                    onClick = onDownload,
                    enabled = !isTransferBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_file_button_${file.id}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ডাউনলোড করুন (${fileType.label})")
                }
            } else if (isPendingPayment) {
                OutlinedButton(
                    onClick = onPayToUnlock,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = StatusPending)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "পেমেন্ট যাচাই চলছে (আবার TrxID পাঠান)",
                        color = StatusPending
                    )
                }
            } else {
                Button(
                    onClick = onPayToUnlock,
                    colors = ButtonDefaults.buttonColors(containerColor = BkashPink),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_pay_button_${file.id}")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("পেমেন্ট করে ডাউনলোড আনলক করুন (৳${file.priceBdt})")
                }
            }
        }
    }
}
