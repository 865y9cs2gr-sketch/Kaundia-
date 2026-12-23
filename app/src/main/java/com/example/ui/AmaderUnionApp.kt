package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.auth.authStateFlow
import com.example.data.auth.isBootstrapAdmin
import com.example.data.auth.performSignOut
import com.example.data.model.BanglaUtils
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.repository.ComplaintRepository
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SubmitScreen
import com.example.ui.screens.TrackScreen
import com.example.ui.theme.LocalUnionColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener automatically transitions */ })
    } else {
        key(user.uid) {
            AuthenticatedUnionShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedUnionShell(user: FirebaseUser) {
    val currentUserId = user.uid
    val initialIsAdmin = isBootstrapAdmin(user)

    val viewModel: AmaderUnionViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = ComplaintRepository(db)
                AmaderUnionViewModel(
                    repository = repository,
                    currentUserId = currentUserId,
                    userDisplayName = user.displayName.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    initialIsAdmin = initialIsAdmin,
                    firebaseUser = user
                )
            }
        }
    )

    AmaderUnionApp(viewModel = viewModel)
}

private data class NavItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun navItemsFor(isAdmin: Boolean): List<NavItem> = listOf(
    NavItem(
        tab = AppTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavItem(
        tab = AppTab.SUBMIT,
        labelRes = R.string.nav_submit,
        selectedIcon = Icons.Rounded.EditNote,
        unselectedIcon = Icons.Outlined.EditNote,
        testTag = "nav_submit"
    ),
    NavItem(
        tab = AppTab.TRACK,
        labelRes = R.string.nav_track,
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_track"
    ),
    NavItem(
        tab = AppTab.MANAGE,
        labelRes = if (isAdmin) R.string.nav_admin else R.string.nav_my_complaints,
        selectedIcon = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.FolderOpen,
        unselectedIcon = if (isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Outlined.FolderOpen,
        testTag = "nav_manage"
    )
)

@Composable
fun AmaderUnionApp(viewModel: AmaderUnionViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val unionColors = LocalUnionColors.current
    val navItems = remember(state.isAdmin) { navItemsFor(state.isAdmin) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (state.showSignOutDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSignOutDialog,
            title = { Text(stringResource(R.string.dialog_sign_out_title)) },
            text = { Text(stringResource(R.string.dialog_sign_out_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissSignOutDialog()
                        performSignOut(credentialManager = credentialManager, scope = scope)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = unionColors.dangerInk),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(stringResource(R.string.menu_sign_out))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissSignOutDialog,
                    modifier = Modifier.testTag("cancel_sign_out_button")
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    val copyTrackingId: (String) -> Unit = { id ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Tracking ID", id))
        viewModel.notifyMessage(context.getString(R.string.msg_id_copied))
    }

    val shareComplaint: (Complaint) -> Unit = { item ->
        val statusLabel = ComplaintStatus.fromKey(item.status).labelBn
        val shareText = buildString {
            appendLine("আমাদের ইউনিয়ন — অভিযোগের সারাংশ")
            appendLine("ট্র্যাকিং নম্বর: ${item.id}")
            appendLine("বিভাগ: ${item.category}")
            appendLine("এলাকা: ওয়ার্ড ${item.ward}, ${item.village}")
            appendLine("বর্তমান অবস্থা: $statusLabel")
            appendLine("তারিখ: ${item.displayDate}")
            appendLine()
            append(item.details)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.btn_share_summary)))
    }

    if (state.activeTab != AppTab.HOME) {
        BackHandler {
            viewModel.selectTab(AppTab.HOME)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    navItems.forEach { item ->
                        val selected = state.activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                NavIconWithBadge(
                                    item = item,
                                    selected = selected,
                                    totalCount = state.stats.total
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        BrandTopBar(
                            userDisplayName = state.userDisplayName,
                            userEmail = state.userEmail,
                            isAdmin = state.isAdmin,
                            onSignOutClick = viewModel::requestSignOut
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AppTabContent(
                            state = state,
                            viewModel = viewModel,
                            onCopyId = copyTrackingId,
                            onShareComplaint = shareComplaint,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    BrandTopBar(
                        userDisplayName = state.userDisplayName,
                        userEmail = state.userEmail,
                        isAdmin = state.isAdmin,
                        onSignOutClick = viewModel::requestSignOut
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavIconWithBadge(
                                        item = item,
                                        selected = selected,
                                        totalCount = state.stats.total
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AppTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopyId = copyTrackingId,
                        onShareComplaint = shareComplaint
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    item: NavItem,
    selected: Boolean,
    totalCount: Int
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.tab == AppTab.MANAGE && totalCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(BanglaUtils.toBanglaDigits(totalCount))
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(item.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(item.labelRes)
        )
    }
}

@Composable
private fun BrandTopBar(
    userDisplayName: String,
    userEmail: String,
    isAdmin: Boolean,
    onSignOutClick: () -> Unit
) {
    val unionColors = LocalUnionColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = unionColors.headerDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = Color(0xFFF2C46D),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD5E7DF)
                )
            }
            if (isAdmin) {
                Surface(
                    color = Color(0x33F2C46D),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.admin_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF2C46D),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("account_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = stringResource(R.string.cd_account_menu),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (userDisplayName.isNotBlank() || userEmail.isNotBlank()) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    if (userDisplayName.isNotBlank()) {
                                        Text(
                                            text = userDisplayName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    if (userEmail.isNotBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            enabled = false,
                            onClick = {}
                        )
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null
                            )
                        },
                        text = { Text(stringResource(R.string.menu_sign_out)) },
                        onClick = {
                            menuExpanded = false
                            onSignOutClick()
                        },
                        modifier = Modifier.testTag("menu_sign_out_item")
                    )
                }
            }
        }
    }
}

@Composable
private fun AppTabContent(
    state: MainUiState,
    viewModel: AmaderUnionViewModel,
    onCopyId: (String) -> Unit,
    onShareComplaint: (Complaint) -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = state.activeTab,
        animationSpec = tween(durationMillis = 180),
        label = "tab_crossfade",
        modifier = modifier.fillMaxSize()
    ) { tab ->
        when (tab) {
            AppTab.HOME -> HomeScreen(
                stats = state.stats,
                recentComplaints = state.complaints,
                isLoading = state.isLoading,
                loadError = state.loadError,
                onSubmitClick = { viewModel.selectTab(AppTab.SUBMIT) },
                onTrackClick = { viewModel.selectTab(AppTab.TRACK) },
                onCategoryClick = { viewModel.openSubmitWithCategory(it) },
                onComplaintClick = { viewModel.openTrackWithId(it) },
                onSeeAllClick = { viewModel.selectTab(AppTab.MANAGE) },
                onCopyId = onCopyId
            )

            AppTab.SUBMIT -> SubmitScreen(
                form = state.form,
                onWardChange = viewModel::onWardChange,
                onVillageChange = viewModel::onVillageChange,
                onCategoryChange = viewModel::onCategoryChange,
                onDetailsChange = viewModel::onDetailsChange,
                onPrivacyModeChange = viewModel::onPrivacyModeChange,
                onNameChange = viewModel::onNameChange,
                onPhoneChange = viewModel::onPhoneChange,
                onConsentChange = viewModel::onConsentChange,
                onSubmitClick = viewModel::submitComplaint,
                onCopyId = onCopyId,
                onTrackId = viewModel::openTrackWithId,
                onStartNew = viewModel::startNewSubmission
            )

            AppTab.TRACK -> TrackScreen(
                trackState = state.track,
                recentIds = state.complaints.map { it.id },
                onQueryChange = viewModel::onTrackQueryChange,
                onSearchClick = viewModel::executeTrackSearch,
                onQuickPickId = viewModel::openTrackWithId,
                onCopyId = onCopyId,
                onShareComplaint = onShareComplaint,
                onGoToSubmit = { viewModel.selectTab(AppTab.SUBMIT) }
            )

            AppTab.MANAGE -> AdminScreen(
                manageState = state.manage,
                stats = state.stats,
                isAdmin = state.isAdmin,
                isLoading = state.isLoading,
                loadError = state.loadError,
                onFilterChange = viewModel::onManageFilterChange,
                onSearchChange = viewModel::onManageSearchChange,
                onUpdateStatus = viewModel::updateComplaintStatus,
                onRequestEdit = viewModel::requestEditComplaint,
                onEditTextChange = viewModel::onEditDetailsTextChange,
                onDismissEdit = viewModel::dismissEditDialog,
                onConfirmEdit = viewModel::confirmEditComplaint,
                onRequestDelete = viewModel::requestDeleteComplaint,
                onDismissDelete = viewModel::dismissDeleteDialog,
                onConfirmDelete = viewModel::confirmDeleteComplaint,
                onCopyId = onCopyId,
                onGoToSubmit = { viewModel.selectTab(AppTab.SUBMIT) },
                onRetry = viewModel::retryLoadComplaints
            )
        }
    }
}
