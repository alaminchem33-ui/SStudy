package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppMember
import com.example.data.model.MemberStatus
import com.example.data.model.NoteFile
import com.example.data.model.NoteFileType
import com.example.data.model.NoteFolder
import com.example.data.model.NotePost
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentRequest
import com.example.data.model.PaymentStatus
import com.example.ui.TransferState
import com.example.ui.UiState
import com.example.ui.theme.BkashPink
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PostsFeedTab(
    postsState: UiState<List<NotePost>>,
    currentUserId: String,
    isAdmin: Boolean,
    unlockedFileIds: Set<String>,
    myPayments: List<PaymentRequest>,
    seenPostIds: Set<String>,
    hasNotifPermission: Boolean,
    transferState: TransferState,
    onRequestNotifPermission: () -> Unit,
    onMarkPostsSeen: (List<NotePost>) -> Unit,
    onOpenPostFolder: (NotePost) -> Unit,
    onDownloadOrPayPost: (NotePost) -> Unit,
    onDeletePost: (NotePost) -> Unit,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var postPendingDelete by remember { mutableStateOf<NotePost?>(null) }

    LaunchedEffect(postsState) {
        if (postsState is UiState.Success) {
            onMarkPostsSeen(postsState.data)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NotificationStatusBanner(
                    hasPermission = hasNotifPermission,
                    onEnableClick = onRequestNotifPermission
                )
            }

            if (isAdmin) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "অ্যাডমিন দ্রুত পোস্ট",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "অ্যাডমিন প্যানেল থেকে নতুন ফাইল আপলোড করলেই তা এখানে পোস্ট হবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onOpenAdminPanel,
                                modifier = Modifier.testTag("posts_to_admin_button")
                            ) {
                                Text("অ্যাডমিন প্যানেল")
                            }
                        }
                    }
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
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
                                text = postsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (postsState.data.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "এখনো কোনো পোস্ট প্রকাশিত হয়নি",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "অ্যাডমিন নতুন কোনো ফাইল পোস্ট করলেই এখানে দেখা যাবে এবং সবার কাছে নোটিফিকেশন যাবে।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(postsState.data, key = { it.id }) { post ->
                            val isAuthor = post.authorUid == currentUserId
                            val isUnlocked = isAuthor || unlockedFileIds.contains(post.fileId)
                            val isPending = !isUnlocked && myPayments.any {
                                it.fileId == post.fileId && it.status == PaymentStatus.PENDING.name
                            }
                            val isNew = !isAuthor && post.id !in seenPostIds

                            NotePostCard(
                                post = post,
                                isAuthor = isAuthor,
                                canDelete = isAdmin || isAuthor,
                                isUnlocked = isUnlocked,
                                isPendingPayment = isPending,
                                isNew = isNew,
                                isTransferBusy = transferState != TransferState.Idle,
                                onOpenFolder = { onOpenPostFolder(post) },
                                onPrimaryAction = { onDownloadOrPayPost(post) },
                                onDelete = { postPendingDelete = post }
                            )
                        }
                    }
                }
            }
        }
    }

    if (postPendingDelete != null) {
        val target = postPendingDelete!!
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            title = { Text("পোস্ট মুছে ফেলবেন?") },
            text = { Text("\"${target.title}\" পোস্ট তালিকা থেকে সরে যাবে (মূল ফাইল ফোল্ডারে থাকবে)।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(target)
                        postPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { postPendingDelete = null }) {
                    Text("না")
                }
            }
        )
    }
}

@Composable
private fun NotificationStatusBanner(
    hasPermission: Boolean,
    onEnableClick: () -> Unit
) {
    val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission
    Surface(
        color = if (needsPrompt) StatusPendingBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (needsPrompt) StatusPending.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (needsPrompt) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = if (needsPrompt) StatusPending else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (needsPrompt) "নোটিফিকেশন বন্ধ আছে" else "নোট পোস্ট নোটিফিকেশন চালু আছে",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (needsPrompt)
                        "নতুন ফাইল পোস্ট হওয়া মাত্রই অ্যালার্ট পেতে অনুমতি দিন।"
                    else
                        "অ্যাডমিন নতুন ফাইল পোস্ট করলেই নোটিফিকেশন পাবেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (needsPrompt) {
                Button(
                    onClick = onEnableClick,
                    modifier = Modifier.testTag("enable_notifications_button")
                ) {
                    Text("চালু করুন")
                }
            }
        }
    }
}

@Composable
private fun NotePostCard(
    post: NotePost,
    isAuthor: Boolean,
    canDelete: Boolean,
    isUnlocked: Boolean,
    isPendingPayment: Boolean,
    isNew: Boolean,
    isTransferBusy: Boolean,
    onOpenFolder: () -> Unit,
    onPrimaryAction: () -> Unit,
    onDelete: () -> Unit
) {
    val fileType = NoteFileType.fromRaw(post.fileType)
    val dateLabel = remember(post.createdAt) {
        val date = post.createdAt?.toDate()
        if (date != null) SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date) else "এইমাত্র"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "অ্যাডমিন পোস্ট • ${post.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (isNew) {
                        Surface(
                            color = BkashPink,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "নতুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "পোস্ট মুছুন",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Text(
                text = post.title,
                style = MaterialTheme.typography.titleLarge
            )

            if (post.message.isNotBlank()) {
                Text(
                    text = post.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FileTypeIconBadge(type = fileType)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.fileName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "ফোল্ডার: ${post.folderName} • ${fileType.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "৳${post.priceBdt}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NagadOrange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ফোল্ডার")
                }

                when {
                    isUnlocked -> {
                        Button(
                            onClick = onPrimaryAction,
                            enabled = !isTransferBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("post_download_button_${post.id}")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAuthor) "ডাউনলোড" else "ডাউনলোড করুন")
                        }
                    }
                    isPendingPayment -> {
                        OutlinedButton(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = StatusPending,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("যাচাই চলছে", color = StatusPending)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onPrimaryAction,
                            colors = ButtonDefaults.buttonColors(containerColor = BkashPink),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("post_pay_button_${post.id}")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পেমেন্ট (৳${post.priceBdt})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPanelTab(
    myFoldersState: UiState<List<NoteFolder>>,
    publishedPostsState: UiState<List<NotePost>>,
    allMembersState: UiState<List<AppMember>>,
    currentUserId: String,
    adminSelectedFolder: NoteFolder?,
    adminFolderFilesState: UiState<List<NoteFile>>,
    pendingIncomingCount: Int,
    transferState: TransferState,
    onCreateFolder: () -> Unit,
    onSelectFolderForExistingPost: (NoteFolder?) -> Unit,
    onUploadAndPostToFolder: (NoteFolder) -> Unit,
    onPublishExistingFilePost: (NoteFolder, NoteFile, String, String) -> Unit,
    onDeletePost: (NotePost) -> Unit,
    onToggleMemberStatus: (AppMember) -> Unit,
    onOpenPayments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val myFolders = (myFoldersState as? UiState.Success)?.data.orEmpty()
    val members = (allMembersState as? UiState.Success)?.data.orEmpty()
    var pickedUploadFolder by remember(myFolders) {
        mutableStateOf(myFolders.firstOrNull())
    }
    var showExistingFilePostDialog by remember { mutableStateOf(false) }
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var memberQuery by remember { mutableStateOf("") }
    var memberStatusFilter by remember { mutableStateOf<MemberStatus?>(null) }

    val activeMemberCount = members.count { MemberStatus.fromRaw(it.status) == MemberStatus.ACTIVE }
    val inactiveMemberCount = members.count { MemberStatus.fromRaw(it.status) == MemberStatus.INACTIVE }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Text(
                                text = "অ্যাডমিন কন্ট্রোল প্যানেল",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "নতুন ফাইল আপলোড করে পোস্ট করুন এবং লগইন করা সকল সদস্যকে এক্টিভ বা ইনএক্টিভ পরিচালনা করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "মোট সদস্য: ${members.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "এক্টিভ: $activeMemberCount • ইনএক্টিভ: $inactiveMemberCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (pendingIncomingCount > 0) {
                            Surface(
                                onClick = onOpenPayments,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "$pendingIncomingCount টি পেমেন্ট আনলক অনুরোধ অপেক্ষমাণ — যাচাই করুন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("admin_subtab_posts")
                    ) {
                        Text("পোস্ট ও আপলোড")
                    }
                    SegmentedButton(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("admin_subtab_members")
                    ) {
                        Text("সদস্য (${members.size})")
                    }
                }
            }

            if (selectedSubTab == 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "নতুন ফাইল আপলোড ও পোস্ট করুন",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (myFolders.isEmpty()) {
                                Text(
                                    text = "পোস্ট করার জন্য প্রথমে একটি ফোল্ডার তৈরি করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onCreateFolder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_create_folder_button")
                                ) {
                                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("প্রথম ফোল্ডার তৈরি করুন")
                                }
                            } else {
                                Text(
                                    text = "ফোল্ডার নির্বাচন করুন:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(myFolders, key = { it.id }) { folder ->
                                        FilterChip(
                                            selected = pickedUploadFolder?.id == folder.id,
                                            onClick = { pickedUploadFolder = folder },
                                            label = { Text(folder.name) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val target = pickedUploadFolder ?: myFolders.first()
                                            onUploadAndPostToFolder(target)
                                        },
                                        enabled = transferState == TransferState.Idle,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(48.dp)
                                            .testTag("admin_upload_post_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("ফাইল আপলোড ও পোস্ট")
                                    }
                                    OutlinedButton(
                                        onClick = onCreateFolder,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(0.8f)
                                            .height(48.dp)
                                    ) {
                                        Text("+ ফোল্ডার")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val target = pickedUploadFolder ?: myFolders.firstOrNull()
                                        onSelectFolderForExistingPost(target)
                                        showExistingFilePostDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_post_existing_button")
                                ) {
                                    Icon(Icons.Rounded.PostAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("আগের আপলোড করা ফাইল পোস্ট করুন")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "প্রকাশিত পোস্টসমূহ",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                when (publishedPostsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = publishedPostsState.message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (publishedPostsState.data.isEmpty()) {
                            item {
                                Text(
                                    text = "এখনো কোনো পোস্ট প্রকাশিত হয়নি।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(publishedPostsState.data, key = { "admin_${it.id}" }) { post ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FileTypeIconBadge(type = NoteFileType.fromRaw(post.fileType))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = post.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${post.fileName} • ${post.folderName} • ৳${post.priceBdt}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onDeletePost(post) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "পোস্ট মুছুন",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = memberQuery,
                        onValueChange = { memberQuery = it },
                        placeholder = { Text("সদস্যের নাম বা ইমেইল খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_member_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = memberStatusFilter == null,
                                onClick = { memberStatusFilter = null },
                                label = { Text("সবাই (${members.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = memberStatusFilter == MemberStatus.ACTIVE,
                                onClick = {
                                    memberStatusFilter = if (memberStatusFilter == MemberStatus.ACTIVE) {
                                        null
                                    } else {
                                        MemberStatus.ACTIVE
                                    }
                                },
                                label = { Text("এক্টিভ ($activeMemberCount)") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = memberStatusFilter == MemberStatus.INACTIVE,
                                onClick = {
                                    memberStatusFilter = if (memberStatusFilter == MemberStatus.INACTIVE) {
                                        null
                                    } else {
                                        MemberStatus.INACTIVE
                                    }
                                },
                                label = { Text("ইনএক্টিভ ($inactiveMemberCount)") }
                            )
                        }
                    }
                }

                when (allMembersState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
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
                                    text = allMembersState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    is UiState.Success -> {
                        val filteredMembers = allMembersState.data.filter { member ->
                            val matchesStatus = memberStatusFilter == null ||
                                MemberStatus.fromRaw(member.status) == memberStatusFilter
                            val matchesQuery = memberQuery.isBlank() ||
                                member.displayName.contains(memberQuery, ignoreCase = true) ||
                                member.email.contains(memberQuery, ignoreCase = true)
                            matchesStatus && matchesQuery
                        }
                        if (filteredMembers.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "কোনো সদস্য পাওয়া যায়নি",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredMembers, key = { "member_${it.uid}" }) { member ->
                                MemberDirectoryCard(
                                    member = member,
                                    isSelfAdmin = member.uid == currentUserId ||
                                        member.email.equals(PaymentConstants.ADMIN_EMAIL, ignoreCase = true),
                                    onToggleStatus = { onToggleMemberStatus(member) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExistingFilePostDialog) {
        PublishExistingFilePostDialog(
            folders = myFolders,
            selectedFolder = adminSelectedFolder,
            filesState = adminFolderFilesState,
            onSelectFolder = onSelectFolderForExistingPost,
            onDismiss = { showExistingFilePostDialog = false },
            onPublish = { folder, file, title, message ->
                onPublishExistingFilePost(folder, file, title, message)
                showExistingFilePostDialog = false
            }
        )
    }
}

@Composable
private fun PublishExistingFilePostDialog(
    folders: List<NoteFolder>,
    selectedFolder: NoteFolder?,
    filesState: UiState<List<NoteFile>>,
    onSelectFolder: (NoteFolder) -> Unit,
    onDismiss: () -> Unit,
    onPublish: (NoteFolder, NoteFile, String, String) -> Unit
) {
    var selectedFile by remember(selectedFolder) { mutableStateOf<NoteFile?>(null) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val files = (filesState as? UiState.Success)?.data.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("আগের ফাইল পোস্ট করুন", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("১. ফোল্ডার বাছাই করুন:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders, key = { it.id }) { folder ->
                        FilterChip(
                            selected = selectedFolder?.id == folder.id,
                            onClick = { onSelectFolder(folder) },
                            label = { Text(folder.name) }
                        )
                    }
                }

                Text("২. ফাইল বাছাই করুন:", style = MaterialTheme.typography.labelLarge)
                when (filesState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    is UiState.Error -> Text(filesState.message, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> {
                        if (files.isEmpty()) {
                            Text(
                                text = "এই ফোল্ডারে কোনো ফাইল নেই।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(files, key = { it.id }) { file ->
                                    FilterChip(
                                        selected = selectedFile?.id == file.id,
                                        onClick = {
                                            selectedFile = file
                                            if (title.isBlank()) {
                                                title = "নতুন নোট: ${file.fileName}"
                                            }
                                        },
                                        label = { Text("${file.fileName} (৳${file.priceBdt})") }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("পোস্টের শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(500) },
                    label = { Text("পোস্টের বিবরণ (ঐচ্ছিক)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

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
                    val folder = selectedFolder
                    val file = selectedFile
                    val cleanTitle = title.trim()
                    when {
                        folder == null -> errorText = "একটি ফোল্ডার বাছাই করুন।"
                        file == null -> errorText = "একটি ফাইল বাছাই করুন।"
                        cleanTitle.isEmpty() -> errorText = "পোস্টের শিরোনাম লিখুন।"
                        else -> onPublish(folder, file, cleanTitle, message.trim())
                    }
                }
            ) {
                Text("পোস্ট প্রকাশ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
