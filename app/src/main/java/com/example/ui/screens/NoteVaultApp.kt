package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOut
import com.example.data.model.FolderAccent
import com.example.data.model.NoteFile
import com.example.data.model.MemberStatus
import com.example.data.model.NoteFolder
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentStatus
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.notifications.NoteNotificationHelper
import com.example.ui.NoteVaultViewModel
import com.example.ui.TransferState
import com.example.ui.UiState
import com.example.ui.theme.BkashPink
import com.example.ui.theme.NagadOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteVaultApp(
    viewModel: NoteVaultViewModel,
    openPostsSignal: Int = 0,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val myFoldersState by viewModel.myFoldersState.collectAsStateWithLifecycle()
    val exploreFoldersState by viewModel.exploreFoldersState.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val folderFilesState by viewModel.folderFilesState.collectAsStateWithLifecycle()
    val publishedPostsState by viewModel.publishedPostsState.collectAsStateWithLifecycle()
    val myMembershipState by viewModel.myMembershipState.collectAsStateWithLifecycle()
    val allMembersState by viewModel.allMembersState.collectAsStateWithLifecycle()
    val adminSelectedFolder by viewModel.adminFolderForExistingPost.collectAsStateWithLifecycle()
    val adminFolderFilesState by viewModel.adminFolderFilesState.collectAsStateWithLifecycle()
    val myUnlocksState by viewModel.myUnlocksState.collectAsStateWithLifecycle()
    val incomingPaymentsState by viewModel.incomingPaymentsState.collectAsStateWithLifecycle()
    val myPaymentsState by viewModel.myPaymentsState.collectAsStateWithLifecycle()
    val transferState by viewModel.transferState.collectAsStateWithLifecycle()
    val lastDownloadedFile by viewModel.lastDownloadedFile.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val isMemberInactive = !viewModel.isAdmin &&
        ((myMembershipState as? UiState.Success)?.data?.status == MemberStatus.INACTIVE.name)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderBeingEdited by remember { mutableStateOf<NoteFolder?>(null) }
    var showUploadDialogForFolder by remember { mutableStateOf<NoteFolder?>(null) }
    var uploadDefaultAsPost by remember { mutableStateOf(false) }
    var fileForPaymentCheckout by remember { mutableStateOf<NoteFile?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(NoteNotificationHelper.hasNotificationPermission(context))
    }
    var promptedNotifOnce by rememberSaveable { mutableStateOf(false) }
    var seenPostIds by remember {
        mutableStateOf(NoteNotificationHelper.getSeenPostIds(context))
    }
    var unseenPostsCount by remember { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NoteNotificationHelper.hasNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        NoteNotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotifPermission &&
            !promptedNotifOnce
        ) {
            promptedNotifOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openPostsSignal) {
        if (openPostsSignal > 0) {
            viewModel.closeFolder()
            selectedTab = 2
        }
    }

    LaunchedEffect(publishedPostsState, hasNotifPermission) {
        val posts = (publishedPostsState as? UiState.Success)?.data
        if (posts != null) {
            unseenPostsCount = NoteNotificationHelper.notifyNewPostsIfNeeded(
                context = context,
                posts = posts,
                currentUserId = viewModel.currentUserId
            )
            seenPostIds = NoteNotificationHelper.getSeenPostIds(context)
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val pendingIncomingCount = (incomingPaymentsState as? UiState.Success)?.data
        ?.count { it.status == PaymentStatus.PENDING.name } ?: 0

    val unlockedFileIds = remember(myUnlocksState) {
        (myUnlocksState as? UiState.Success)?.data?.map { it.fileId }?.toSet() ?: emptySet()
    }
    val myPaymentsList = (myPaymentsState as? UiState.Success)?.data.orEmpty()

    if (isMemberInactive) {
        InactiveAccountScreen(
            userName = viewModel.currentUserName.ifBlank { viewModel.currentUserEmail },
            userEmail = viewModel.currentUserEmail,
            onSignOut = {
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            },
            modifier = modifier
        )
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = viewModel.currentUserName.ifBlank { viewModel.currentUserEmail },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.closeFolder()
                                selectedTab = 2
                            },
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unseenPostsCount > 0) {
                                        Badge { Text(unseenPostsCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "নোট পোস্ট নোটিফিকেশন"
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(id = R.string.sign_out)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail && selectedFolder == null) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                            label = { Text(stringResource(id = R.string.nav_my_folders), maxLines = 1) },
                            modifier = Modifier.testTag("nav_my_folders")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                            label = { Text(stringResource(id = R.string.nav_explore), maxLines = 1) },
                            modifier = Modifier.testTag("nav_explore")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unseenPostsCount > 0) {
                                            Badge { Text(unseenPostsCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(id = R.string.nav_posts), maxLines = 1) },
                            modifier = Modifier.testTag("nav_posts")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingIncomingCount > 0) {
                                            Badge { Text(pendingIncomingCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(id = R.string.nav_payments), maxLines = 1) },
                            modifier = Modifier.testTag("nav_payments")
                        )
                        if (viewModel.isAdmin) {
                            NavigationBarItem(
                                selected = selectedTab == 4,
                                onClick = { selectedTab = 4 },
                                icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                label = { Text(stringResource(id = R.string.nav_admin), maxLines = 1) },
                                modifier = Modifier.testTag("nav_admin")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val activeSel = selectedFolder
                if (activeSel == null && selectedTab == 0) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateFolderDialog = true },
                        icon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                        text = { Text(stringResource(id = R.string.create_folder)) },
                        modifier = Modifier.testTag("create_folder_fab")
                    )
                } else if (activeSel != null && activeSel.folder.ownerUid == viewModel.currentUserId) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            uploadDefaultAsPost = viewModel.isAdmin
                            showUploadDialogForFolder = activeSel.folder
                        },
                        icon = { Icon(Icons.Rounded.CloudUpload, contentDescription = null) },
                        text = { Text(stringResource(id = R.string.upload_note)) },
                        modifier = Modifier.testTag("upload_note_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0 && selectedFolder == null,
                            onClick = {
                                viewModel.closeFolder()
                                selectedTab = 0
                            },
                            icon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                            label = { Text(stringResource(id = R.string.nav_my_folders)) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1 && selectedFolder == null,
                            onClick = {
                                viewModel.closeFolder()
                                selectedTab = 1
                            },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                            label = { Text(stringResource(id = R.string.nav_explore)) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2 && selectedFolder == null,
                            onClick = {
                                viewModel.closeFolder()
                                selectedTab = 2
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unseenPostsCount > 0) {
                                            Badge { Text(unseenPostsCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(id = R.string.nav_posts)) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3 && selectedFolder == null,
                            onClick = {
                                viewModel.closeFolder()
                                selectedTab = 3
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingIncomingCount > 0) {
                                            Badge { Text(pendingIncomingCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(id = R.string.nav_payments)) }
                        )
                        if (viewModel.isAdmin) {
                            NavigationRailItem(
                                selected = selectedTab == 4 && selectedFolder == null,
                                onClick = {
                                    viewModel.closeFolder()
                                    selectedTab = 4
                                },
                                icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                label = { Text(stringResource(id = R.string.nav_admin)) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedVisibility(visible = transferState != TransferState.Idle) {
                        when (val state = transferState) {
                            is TransferState.Uploading -> {
                                TransferBanner(
                                    title = "আপলোড হচ্ছে: ${state.fileName}",
                                    progress = state.progress
                                )
                            }
                            is TransferState.Downloading -> {
                                TransferBanner(
                                    title = "ডাউনলোড হচ্ছে: ${state.fileName}",
                                    progress = state.progress
                                )
                            }
                            TransferState.Idle -> {}
                        }
                    }

                    val activeSel = selectedFolder
                    if (activeSel != null) {
                        FolderDetailScreen(
                            folder = activeSel.folder,
                            currentUserId = viewModel.currentUserId,
                            filesState = folderFilesState,
                            unlockedFileIds = unlockedFileIds,
                            myPayments = myPaymentsList,
                            transferState = transferState,
                            onBack = { viewModel.closeFolder() },
                            onUploadClick = {
                                uploadDefaultAsPost = viewModel.isAdmin
                                showUploadDialogForFolder = activeSel.folder
                            },
                            onEditFolderClick = { folderBeingEdited = activeSel.folder },
                            onDeleteFolderClick = { viewModel.deleteFolder(activeSel.folder) },
                            onDownloadFile = { file -> viewModel.downloadFile(context, file) },
                            onPayForFile = { file -> fileForPaymentCheckout = file },
                            onDeleteFile = { file -> viewModel.deleteFile(file) }
                        )
                    } else {
                        when (selectedTab) {
                            0 -> MyFoldersTab(
                                foldersState = myFoldersState,
                                pendingIncomingCount = pendingIncomingCount,
                                onCreateFolder = { showCreateFolderDialog = true },
                                onOpenFolder = { folder -> viewModel.openFolder(folder, fromMyFolders = true) },
                                onQuickUpload = { folder ->
                                    uploadDefaultAsPost = viewModel.isAdmin
                                    showUploadDialogForFolder = folder
                                },
                                onOpenPayments = { selectedTab = 3 }
                            )
                            1 -> ExploreFoldersTab(
                                foldersState = exploreFoldersState,
                                currentUserId = viewModel.currentUserId,
                                onOpenFolder = { folder ->
                                    viewModel.openFolder(
                                        folder,
                                        fromMyFolders = folder.ownerUid == viewModel.currentUserId
                                    )
                                }
                            )
                            2 -> PostsFeedTab(
                                postsState = publishedPostsState,
                                currentUserId = viewModel.currentUserId,
                                isAdmin = viewModel.isAdmin,
                                unlockedFileIds = unlockedFileIds,
                                myPayments = myPaymentsList,
                                seenPostIds = seenPostIds,
                                hasNotifPermission = hasNotifPermission,
                                transferState = transferState,
                                onRequestNotifPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    }
                                },
                                onMarkPostsSeen = { posts ->
                                    NoteNotificationHelper.markPostsAsSeen(context, posts.map { it.id })
                                    seenPostIds = NoteNotificationHelper.getSeenPostIds(context)
                                    unseenPostsCount = 0
                                },
                                onOpenPostFolder = { post -> viewModel.openPostFolder(post) },
                                onDownloadOrPayPost = { post ->
                                    viewModel.triggerPostFileAction(
                                        context = context,
                                        post = post,
                                        unlockedFileIds = unlockedFileIds,
                                        onRequirePayment = { file -> fileForPaymentCheckout = file }
                                    )
                                },
                                onDeletePost = { post -> viewModel.deletePost(post) },
                                onOpenAdminPanel = { selectedTab = 4 }
                            )
                            3 -> PaymentsTab(
                                incomingPaymentsState = incomingPaymentsState,
                                myPaymentsState = myPaymentsState,
                                onApprove = { req -> viewModel.approvePayment(req) },
                                onReject = { req -> viewModel.rejectPayment(req) }
                            )
                            else -> AdminPanelTab(
                                myFoldersState = myFoldersState,
                                publishedPostsState = publishedPostsState,
                                allMembersState = allMembersState,
                                currentUserId = viewModel.currentUserId,
                                adminSelectedFolder = adminSelectedFolder,
                                adminFolderFilesState = adminFolderFilesState,
                                pendingIncomingCount = pendingIncomingCount,
                                transferState = transferState,
                                onCreateFolder = { showCreateFolderDialog = true },
                                onSelectFolderForExistingPost = { folder ->
                                    viewModel.setAdminFolderForExistingPost(folder)
                                },
                                onUploadAndPostToFolder = { folder ->
                                    uploadDefaultAsPost = true
                                    showUploadDialogForFolder = folder
                                },
                                onPublishExistingFilePost = { folder, file, title, message ->
                                    viewModel.publishExistingFileAsPost(folder, file, title, message)
                                },
                                onDeletePost = { post -> viewModel.deletePost(post) },
                                onToggleMemberStatus = { member -> viewModel.toggleMemberStatus(member) },
                                onOpenPayments = { selectedTab = 3 }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateEditFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name, desc, price, accent, published ->
                viewModel.createFolder(name, desc, price, accent, published)
                showCreateFolderDialog = false
            }
        )
    }

    if (folderBeingEdited != null) {
        val target = folderBeingEdited!!
        CreateEditFolderDialog(
            initialFolder = target,
            onDismiss = { folderBeingEdited = null },
            onConfirm = { name, desc, price, accent, published ->
                viewModel.updateFolder(target, name, desc, price, accent, published)
                folderBeingEdited = null
            }
        )
    }

    if (showUploadDialogForFolder != null) {
        val targetFolder = showUploadDialogForFolder!!
        UploadFileDialog(
            folder = targetFolder,
            isAdmin = viewModel.isAdmin,
            defaultPublishAsPost = uploadDefaultAsPost,
            onDismiss = { showUploadDialogForFolder = null },
            onUpload = { uri, fileName, priceBdt, published, publishAsPost, postTitle, postMessage ->
                viewModel.uploadFile(
                    context = context,
                    folder = targetFolder,
                    fileUri = uri,
                    customFileName = fileName,
                    priceBdt = priceBdt,
                    published = published,
                    publishAsPost = publishAsPost,
                    postTitle = postTitle,
                    postMessage = postMessage
                )
                showUploadDialogForFolder = null
            }
        )
    }

    if (fileForPaymentCheckout != null) {
        val targetFile = fileForPaymentCheckout!!
        PaymentCheckoutDialog(
            file = targetFile,
            isOwnerPreview = targetFile.ownerUid == viewModel.currentUserId,
            onDismiss = { fileForPaymentCheckout = null },
            onSubmit = { method, sender, trxId, amount, note ->
                viewModel.submitPayment(targetFile, method, sender, trxId, amount, note)
                fileForPaymentCheckout = null
            }
        )
    }

    if (lastDownloadedFile != null) {
        DownloadedFileReadyDialog(
            result = lastDownloadedFile!!,
            onDismiss = { viewModel.clearLastDownloadedFile() }
        )
    }
}

@Composable
private fun TransferBanner(title: String, progress: Float) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MyFoldersTab(
    foldersState: UiState<List<NoteFolder>>,
    pendingIncomingCount: Int,
    onCreateFolder: () -> Unit,
    onOpenFolder: (NoteFolder) -> Unit,
    onQuickUpload: (NoteFolder) -> Unit,
    onOpenPayments: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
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
                        Text(
                            text = "আপনার নোট ফোল্ডারসমূহ",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "বিষয়ভিত্তিক আলাদা ফোল্ডারে PDF, DOC ও JPG নোট আপলোড করুন। অন্যরা বিকাশ (${PaymentConstants.BKASH_NUMBER}) বা নগদ (${PaymentConstants.NAGAD_NUMBER})-এ পেমেন্ট করলে ডাউনলোড করতে পারবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        if (pendingIncomingCount > 0) {
                            Surface(
                                onClick = onOpenPayments,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "$pendingIncomingCount টি পেমেন্ট যাচাইয়ের অপেক্ষায় আছে — ট্যাপ করুন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            when (foldersState) {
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
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                text = foldersState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (foldersState.data.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                        contentDescription = "কোনো ফোল্ডার নেই",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(170.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                    Text(
                                        text = "এখনো কোনো ফোল্ডার তৈরি হয়নি",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "নতুন ফোল্ডার তৈরি করে আপনার PDF, DOC ও JPG নোট আপলোড শুরু করুন।",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onCreateFolder,
                                        modifier = Modifier.testTag("empty_create_folder_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("প্রথম ফোল্ডার তৈরি করুন")
                                    }
                                }
                            }
                        }
                    } else {
                        items(foldersState.data, key = { it.id }) { folder ->
                            FolderCard(
                                folder = folder,
                                isOwner = true,
                                onClick = { onOpenFolder(folder) },
                                onQuickUpload = { onQuickUpload(folder) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreFoldersTab(
    foldersState: UiState<List<NoteFolder>>,
    currentUserId: String,
    onOpenFolder: (NoteFolder) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ফোল্ডার বা বিষয়ের নাম খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = BkashPink
                        )
                        Text(
                            text = "পেইড নোট ডাউনলোডের জন্য বিকাশ: ${PaymentConstants.BKASH_NUMBER} ও নগদ: ${PaymentConstants.NAGAD_NUMBER}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (foldersState) {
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
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                text = foldersState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val filtered = foldersState.data.filter { folder ->
                        searchQuery.isBlank() ||
                            folder.name.contains(searchQuery, ignoreCase = true) ||
                            folder.description.contains(searchQuery, ignoreCase = true) ||
                            folder.ownerName.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text(
                                    text = "কোনো পাবলিক নোট ফোল্ডার পাওয়া যায়নি।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { folder ->
                            FolderCard(
                                folder = folder,
                                isOwner = folder.ownerUid == currentUserId,
                                onClick = { onOpenFolder(folder) },
                                onQuickUpload = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderCard(
    folder: NoteFolder,
    isOwner: Boolean,
    onClick: () -> Unit,
    onQuickUpload: (() -> Unit)?
) {
    val accent = accentColor(FolderAccent.fromRaw(folder.accentKey))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("folder_card_${folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (folder.description.isNotBlank()) {
                    Text(
                        text = folder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${folder.fileCount} টি ফাইল",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (folder.defaultPriceBdt == 0L) "ফ্রি" else "৳${folder.defaultPriceBdt}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (folder.defaultPriceBdt == 0L) MaterialTheme.colorScheme.primary else NagadOrange
                    )
                    if (!isOwner) {
                        Text(
                            text = "• ${folder.ownerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = if (folder.published) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = if (folder.published) "পাবলিক" else "প্রাইভেট",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (isOwner && onQuickUpload != null) {
                Surface(
                    onClick = onQuickUpload,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = "ফাইল আপলোড করুন",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
