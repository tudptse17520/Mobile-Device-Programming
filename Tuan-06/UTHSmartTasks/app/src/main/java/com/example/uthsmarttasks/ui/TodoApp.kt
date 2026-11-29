package com.example.uthsmarttasks.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.viewmodel.TaskViewModel
import com.example.uthsmarttasks.viewmodel.TaskFilter
import com.example.uthsmarttasks.viewmodel.NotificationViewModel
import com.example.uthsmarttasks.viewmodel.SettingsViewModel
import com.example.uthsmarttasks.viewmodel.ProfileViewModel
import com.example.uthsmarttasks.viewmodel.AvatarUiState
import com.example.uthsmarttasks.data.NotificationPreferences
import com.example.uthsmarttasks.auth.model.AuthUiState
import com.example.uthsmarttasks.auth.ui.AuthViewModel
import com.example.uthsmarttasks.notifications.TaskReminder
import kotlinx.coroutines.delay

private enum class Page { START, HOME, LIST, ADD, EDIT, DETAIL, SETTINGS, PROFILE, NOTIFICATIONS, NOTIFICATION_DEMO, ONBOARDING, LOGIN }

@Composable
fun TodoApp(
    viewModel: TaskViewModel,
    authViewModel: AuthViewModel,
    requestNotificationPermissionOnHome: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val profileError by authViewModel.profileError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationFactory = remember(viewModel, context) {
        NotificationViewModel.factory(viewModel.uiState, NotificationPreferences(context.applicationContext))
    }
    val notifications: NotificationViewModel = viewModel(factory = notificationFactory)
    val notificationState by notifications.uiState.collectAsStateWithLifecycle()
    val settingsFactory = remember(viewModel) { SettingsViewModel.factory(viewModel.settingsRepository) }
    val preferences: SettingsViewModel = viewModel(factory = settingsFactory)
    val settings by preferences.settings.collectAsStateWithLifecycle()
    val profileFactory = remember(viewModel, context) { ProfileViewModel.factory(viewModel.uiState, context) }
    val profile: ProfileViewModel = viewModel(factory = profileFactory)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) TaskReminder.restore(context)
    }
    val notificationPermission = Manifest.permission.POST_NOTIFICATIONS
    fun needsNotificationPermission() = Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, notificationPermission) != PackageManager.PERMISSION_GRANTED

    fun requestNotificationPermission() {
        if (!needsNotificationPermission()) return
        notificationPermissionLauncher.launch(notificationPermission)
        notifications.recordPermissionRequest()
    }

    var guestMode by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(if (authState is AuthUiState.Success) Page.HOME.name else Page.START.name) }
    var selectedTaskId by rememberSaveable { mutableIntStateOf(2) }
    val selectedTask = state.tasks.firstOrNull { it.id == selectedTaskId }
    var detailReturn by rememberSaveable { mutableStateOf(Page.LIST.name) }
    var addReturn by rememberSaveable { mutableStateOf(Page.HOME.name) }
    var notificationsReturn by rememberSaveable { mutableStateOf(Page.HOME.name) }
    val go = { next: Page ->
        if (next == Page.DETAIL && page in listOf(Page.HOME.name, Page.LIST.name)) detailReturn = page
        if (next == Page.ADD) {
            addReturn = page
            viewModel.openTaskForm()
        }
        if (next == Page.EDIT) viewModel.openTaskForm(selectedTask)
        if (next == Page.NOTIFICATIONS) notificationsReturn = page
        if (next == Page.LIST && page != Page.LIST.name) viewModel.loadTasksOnListEntry()
        page = next.name
    }
    val openTask = { id: Int ->
        selectedTaskId = id
        go(Page.DETAIL)
        viewModel.loadTask(id) {
            if (page == Page.DETAIL.name && selectedTaskId == id) page = detailReturn
        }
    }
    BackHandler(enabled = page != Page.HOME.name && page != Page.START.name) {
        if (page == Page.ADD.name || page == Page.EDIT.name) viewModel.closeTaskForm()
        page = when (Page.valueOf(page)) {
            Page.DETAIL -> detailReturn
            Page.ADD -> addReturn
            Page.EDIT -> Page.DETAIL.name
            Page.PROFILE -> Page.SETTINGS.name
            Page.NOTIFICATIONS -> notificationsReturn
            Page.NOTIFICATION_DEMO -> Page.SETTINGS.name
            Page.LOGIN -> Page.ONBOARDING.name
            Page.ONBOARDING -> Page.LOGIN.name
            else -> Page.HOME.name
        }
    }
    LifecycleResumeEffect(notifications) {
        notifications.refreshTime()
        viewModel.refreshDate()
        onPauseOrDispose { }
    }
    LaunchedEffect(page) {
        notifications.refreshTime()
        viewModel.refreshDate()
        if (page != Page.LIST.name) viewModel.searchTasks("")
    }
    LaunchedEffect(state.message) {
        if (state.message != null && !state.messageIsError) { delay(3_000); viewModel.clearMessage() }
    }
    LaunchedEffect(guestMode, state.cloudUid) {
        if (guestMode) viewModel.startGuestSession()
    }
    LaunchedEffect(page, settings.remindersEnabled, settings.dailySummary) {
        val remindersInUse = settings.remindersEnabled || settings.dailySummary
        if (requestNotificationPermissionOnHome && page == Page.HOME.name && remindersInUse &&
            !notifications.permissionRequested
        ) {
            requestNotificationPermission()
        }
    }
    val activity = context as? Activity
    val isDark = MaterialTheme.colorScheme.background == Color.Black
    val screenStatusBarColor = when {
        page == Page.START.name -> Blue
        page == Page.ONBOARDING.name || page == Page.LOGIN.name -> Color.White
        else -> MaterialTheme.colorScheme.background
    }
    SideEffect {
        activity?.window?.apply {
            statusBarColor = screenStatusBarColor.toArgb()
            navigationBarColor = if (isDark) Color.Black.toArgb() else Color.White.toArgb()
            WindowCompat.getInsetsController(this, decorView).apply {
                isAppearanceLightStatusBars = !isDark && page != Page.START.name
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    LaunchedEffect(authState) {
        if (authState is AuthUiState.Success && page in listOf(Page.START.name, Page.ONBOARDING.name, Page.LOGIN.name)) {
            guestMode = false
            go(Page.HOME)
        } else if (authState is AuthUiState.Idle && !guestMode && page == Page.HOME.name) {
            go(Page.START)
        }
    }
    LaunchedEffect(page, authState) {
        if (page == Page.START.name && authState !is AuthUiState.Success) {
            delay(2_000)
            if (page == Page.START.name) go(Page.ONBOARDING)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = screenStatusBarColor,
        bottomBar = {
            val showingNotifications = page == Page.NOTIFICATIONS.name || page == Page.NOTIFICATION_DEMO.name
            if (page == Page.HOME.name || page == Page.LIST.name || page == Page.SETTINGS.name || showingNotifications) {
                Box(Modifier.background(MaterialTheme.colorScheme.surface)) {
                    HorizontalDivider(color = if (isDark) SurfaceGray else Color(0xFFE5E5EA))
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().height(62.dp).padding(start = 8.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.Top) {
                        BottomNavItem("Trang chủ", R.drawable.ic_figma_home, page == Page.HOME.name, { go(Page.HOME) })
                        BottomNavItem("Danh sách", R.drawable.ic_figma_list, page == Page.LIST.name, { go(Page.LIST) })
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            FloatingActionButton(onClick = { go(Page.ADD) }, modifier = Modifier.offset(y = (-20).dp).size(56.dp), shape = CircleShape, containerColor = Blue, contentColor = Color.White, elevation = FloatingActionButtonDefaults.elevation(8.dp)) {
                                Icon(painterResource(R.drawable.ic_figma_add), "Thêm mới", modifier = Modifier.size(26.dp))
                            }
                        }
                        BottomNavItem("Thông báo", R.drawable.ic_figma_notifications, showingNotifications, { go(Page.NOTIFICATIONS) })
                        BottomNavItem("Cài đặt", R.drawable.ic_figma_settings, page == Page.SETTINGS.name, { go(Page.SETTINGS) })
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            val showTaskStatus = page !in listOf(Page.START.name, Page.ONBOARDING.name, Page.LOGIN.name)
            val screen = Page.valueOf(page)
            val hasSkeleton = when (screen) {
                Page.HOME, Page.LIST -> state.showListSkeleton
                Page.NOTIFICATIONS -> notificationState.showSkeleton
                else -> false
            }
            if (showTaskStatus && state.loading && !hasSkeleton) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.message?.takeIf { showTaskStatus }?.let { message ->
                Surface(color = if (state.demoMode) PaleBlue else MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        if (state.messageIsError && page in listOf(Page.HOME.name, Page.LIST.name, Page.NOTIFICATIONS.name, Page.PROFILE.name)) TextButton(onClick = viewModel::loadTasks, enabled = !state.loading) { Text("Thử lại") }
                        TextButton(onClick = viewModel::clearMessage) { Text("Đóng") }
                    }
                }
            }
            when (screen) {
                Page.HOME -> {
                    val home by viewModel.home.collectAsStateWithLifecycle()
                    HomeScreen(
                        state = home,
                        hasUnreadNotifications = notificationState.hasUnread,
                        displayName = (authState as? AuthUiState.Success)?.displayName,
                        onTask = openTask,
                        onDone = viewModel::toggleDone,
                        onRefresh = { viewModel.showTasks(TaskFilter.ALL); go(Page.LIST) },
                        onNotifications = { go(Page.NOTIFICATIONS) },
                        onCategory = { category -> viewModel.showTasks(category); go(Page.LIST) },
                        onProfile = { go(Page.PROFILE) }
                    )
                }
                Page.LIST -> {
                    val list by viewModel.list.collectAsStateWithLifecycle()
                    TaskListScreen(
                        state = list,
                        onTask = openTask,
                        onDone = viewModel::toggleDone,
                        onFilter = viewModel::showTasks,
                        onSearch = viewModel::searchTasks
                    )
                }
                Page.ADD, Page.EDIT -> {
                    val editing = page == Page.EDIT.name
                    val form by viewModel.taskForm.collectAsStateWithLifecycle()
                    if (editing && selectedTask == null) {
                        EmptyDetail { viewModel.closeTaskForm(); go(Page.LIST) }
                    } else {
                        AddTaskScreen(
                            form = form,
                            loading = state.loading,
                            onChange = viewModel::editTaskForm,
                            onDateShortcut = viewModel::chooseTaskDate,
                            onBack = {
                                viewModel.closeTaskForm()
                                page = if (editing) Page.DETAIL.name else addReturn
                            },
                            onSave = {
                                viewModel.saveTaskForm { id ->
                                    selectedTaskId = id
                                    if (!editing) detailReturn = addReturn
                                    go(Page.DETAIL)
                                }
                            }
                        )
                    }
                }
                Page.DETAIL -> if (selectedTask != null) DetailScreen(
                    state = viewModel.detail(selectedTask),
                    backLabel = when (Page.valueOf(detailReturn)) {
                        Page.HOME -> "Trang chủ"
                        Page.SETTINGS -> "Cài đặt"
                        Page.NOTIFICATIONS -> "Thông báo"
                        Page.NOTIFICATION_DEMO -> "Thông báo"
                        else -> "Danh sách"
                    },
                    onBack = { page = detailReturn },
                    onEdit = { go(Page.EDIT) },
                    onDone = viewModel::toggleDone,
                    onAddSubtask = viewModel::addSubtask,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onEditSubtask = viewModel::editSubtask,
                    onDeleteSubtask = viewModel::deleteSubtask,
                    onDelete = { task -> viewModel.deleteTask(task) { page = detailReturn } }
                ) else EmptyDetail { page = detailReturn }
                Page.SETTINGS -> SettingsScreen(
                    settings = settings,
                    authState = authState,
                    onTheme = preferences::setTheme,
                    onAccent = preferences::setAccent,
                    onFontScale = preferences::setFontScale,
                    onReminders = preferences::setReminders,
                    onSound = preferences::setNotificationSound,
                    onDailySummary = preferences::setDailySummary,
                    onNotifications = { go(Page.NOTIFICATIONS) },
                    pushTokenControl = {
                        val pushToken by preferences.pushToken.collectAsStateWithLifecycle()
                        PushTestControl(pushToken, preferences::requestPushToken, preferences::finishCopy, preferences::leavePushTokenControl)
                    },
                    onNotificationDemo = {
                        notifications.startDemo()
                        go(Page.NOTIFICATION_DEMO)
                    },
                    onRequestNotifications = {
                        if (needsNotificationPermission()) requestNotificationPermission()
                        else TaskReminder.restore(context)
                    },
                    onNotificationSettings = {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    },
                    onExactAlarmSettings = if (Build.VERSION.SDK_INT >= 31) {
                        {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.fromParts("package", context.packageName, null)))
                        }
                    } else null,
                    onProfile = { go(Page.PROFILE) },
                    onOnboarding = { go(Page.ONBOARDING) },
                    onSignOut = {
                        guestMode = false
                        authViewModel.signOut(context)
                        go(Page.LOGIN)
                    }
                )
                Page.PROFILE -> {
                    val avatar by profile.avatar.collectAsStateWithLifecycle()
                    val summary by profile.taskSummary.collectAsStateWithLifecycle()
                    val profileUpdating by authViewModel.profileUpdating.collectAsStateWithLifecycle()
                    val uid = state.cloudUid
                    DisposableEffect(profile, uid) {
                        profile.showAvatar(uid)
                        onDispose { profile.clearAvatar() }
                    }
                    ProfileScreen(
                        taskSummary = summary,
                        authState = authState,
                        avatar = if (avatar.uid == uid) avatar else AvatarUiState(),
                        onAvatarSelected = { uri -> if (uid != null) profile.selectAvatar(uid, uri) },
                        onBack = { go(Page.SETTINGS) },
                        onLogin = { go(Page.LOGIN) },
                        onUpdateName = authViewModel::updateDisplayName,
                        profileUpdating = profileUpdating,
                        profileError = profileError,
                        onDismissProfileError = authViewModel::dismissProfileError,
                        onSync = viewModel::loadTasks,
                        onSignOut = { guestMode = false; authViewModel.signOut(context); go(Page.LOGIN) }
                    )
                }
                Page.NOTIFICATIONS -> NotificationsScreen(
                    items = notificationState.items,
                    showSkeleton = notificationState.showSkeleton,
                    onMarkRead = { keys -> notifications.markTaskNotificationsRead(notificationState.accountUid, keys) },
                    onAddTask = { go(Page.ADD) },
                    onReminderSettings = { go(Page.SETTINGS) }
                )
                Page.NOTIFICATION_DEMO -> {
                    val items by notifications.notifications.collectAsStateWithLifecycle()
                    LaunchedEffect(notifications) { notifications.startDemoIfNeeded() }
                    NotificationsScreen(
                        items = items,
                        onMarkRead = notifications::markRead,
                        onAddTask = { go(Page.ADD) },
                        onReminderSettings = { go(Page.SETTINGS) },
                        onReplay = notifications::startDemo
                    )
                }
                Page.START -> StartScreen(onContinue = { go(Page.ONBOARDING) })
                Page.ONBOARDING -> OnboardingScreen(onContinue = { go(if (authState is AuthUiState.Success) Page.HOME else Page.LOGIN) }, onSkip = { go(if (authState is AuthUiState.Success) Page.HOME else Page.LOGIN) })
                Page.LOGIN -> LoginScreen(
                    onBack = { go(Page.ONBOARDING) },
                    onContinue = {
                        authViewModel.signInWithGoogle(context.getString(R.string.default_web_client_id)) { request ->
                            CredentialManager.create(context).getCredential(context, request)
                        }
                    },
                    onGuest = { guestMode = true; go(Page.HOME) },
                    loading = authState is AuthUiState.Loading,
                    errorMessage = (authState as? AuthUiState.Error)?.message
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(label: String, iconRes: Int, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.weight(1f).height(50.dp).selectable(selected, role = Role.Tab, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Icon(painterResource(iconRes), null, tint = if (selected) LinkBlue else Muted, modifier = Modifier.size(24.dp))
        Text(label, color = if (selected) LinkBlue else Muted, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}
