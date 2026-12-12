package com.example.uthsmarttasks.ui

import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.BuildConfig
import com.example.uthsmarttasks.data.TodoSettings
import com.example.uthsmarttasks.viewmodel.PushTokenState
import com.example.uthsmarttasks.auth.model.AuthUiState
import com.example.uthsmarttasks.ui.theme.TodoAccents
import com.example.uthsmarttasks.notifications.TaskReminder
import kotlinx.coroutines.CancellationException

@Composable
internal fun SettingsScreen(
    settings: TodoSettings,
    authState: AuthUiState,
    onTheme: (String) -> Unit,
    onAccent: (String) -> Unit,
    onFontScale: (Float) -> Unit,
    onReminders: (Boolean) -> Unit,
    onSound: (Boolean) -> Unit,
    onDailySummary: (Boolean) -> Unit,
    onNotifications: () -> Unit,
    onNotificationDemo: () -> Unit,
    pushTokenControl: @Composable () -> Unit,
    onRequestNotifications: () -> Unit,
    onNotificationSettings: () -> Unit,
    onExactAlarmSettings: (() -> Unit)?,
    onProfile: () -> Unit,
    onOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    val user = authState as? AuthUiState.Success
    val context = LocalContext.current
    var deviceNotificationsEnabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    var exactAlarmEnabled by remember { mutableStateOf(TaskReminder.canScheduleExactly(context)) }
    LifecycleResumeEffect(context) {
        deviceNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exactAlarmEnabled = TaskReminder.canScheduleExactly(context)
        onPauseOrDispose { }
    }
    var showLanguageInfo by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(topAfterStatusBar(60.dp)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Cài đặt", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Avatar(user?.displayName ?: "Khách", size = 44.dp, onClick = onProfile)
        }
        SectionCaption("GIAO DIỆN", top = 14.dp)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("light" to "Sáng", "dark" to "Tối", "auto" to "Tự động").forEach { (id, label) ->
                        Column(Modifier.weight(1f).clickable { onTheme(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            ThemePreview(id, selected = settings.themeId == id)
                            Text(label, color = if (settings.themeId == id) Blue else Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
                HorizontalDivider(color = RowDivider)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Màu chủ đạo", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TodoAccents.forEach { (id, color) ->
                            val selected = settings.accentId == id
                            Box(Modifier.size(44.dp).semantics { contentDescription = "Màu $id" }
                                .selectable(selected, role = Role.RadioButton) { onAccent(id) }, contentAlignment = Alignment.Center) {
                                if (selected) Box(Modifier.size(34.dp).border(2.dp, color, CircleShape))
                                Box(Modifier.size(26.dp).background(color, CircleShape))
                            }
                        }
                    }
                }
                HorizontalDivider(color = RowDivider)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cỡ chữ", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("A", color = Muted, style = MaterialTheme.typography.labelSmall)
                    FontScaleControl(settings.fontScale, onFontScale)
                    Text("A", color = Muted, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        SectionCaption("THÔNG BÁO")
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                SettingsSwitchRow("Nhắc việc", "Báo trước hạn chót 15 phút", settings.remindersEnabled) { enabled ->
                    if (enabled) onRequestNotifications()
                    onReminders(enabled)
                }
                HorizontalDivider(color = RowDivider)
                SettingsSwitchRow("Âm thanh", "Phát âm khi có thông báo", settings.notificationSound, onSound)
                HorizontalDivider(color = RowDivider)
                SettingsSwitchRow("Tổng kết cuối ngày", "Gửi lúc 21:00 mỗi tối", settings.dailySummary) { enabled ->
                    if (enabled) onRequestNotifications()
                    onDailySummary(enabled)
                }
                HorizontalDivider(color = RowDivider)
                SettingRow("Demo thông báo MVVM", "Hiển thị thông báo mẫu trong 10 giây", onClick = onNotificationDemo)
            }
        }

        SectionCaption("CHUNG")
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                SettingRow("Ngôn ngữ", "Tiếng Việt", onClick = { showLanguageInfo = true }, valueAtEnd = true)
                HorizontalDivider(color = RowDivider)
                SettingRow("Giới thiệu UTH Todo", "Phiên bản ${BuildConfig.VERSION_NAME}", onClick = onOnboarding, valueAtEnd = true)
            }
        }

        SectionCaption("THÔNG BÁO ANDROID")
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                SettingRow("Thông báo trên điện thoại",
                    if (deviceNotificationsEnabled) "Cài đặt" else "Đang tắt",
                    onClick = onNotificationSettings)
                if (onExactAlarmSettings != null) {
                    HorizontalDivider(color = SurfaceGray)
                    SettingRow("Nhắc đúng giờ", if (exactAlarmEnabled) "Đã bật" else "Cấp quyền",
                        onClick = onExactAlarmSettings)
                }
                if (BuildConfig.DEBUG) {
                    HorizontalDivider(color = SurfaceGray)
                    pushTokenControl()
                }
            }
        }

        SectionCaption("TÀI KHOẢN")
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            SettingRow("Hồ sơ", user?.email ?: "Khách · Chưa liên kết", onClick = onProfile)
            HorizontalDivider(color = SurfaceGray)
            SettingRow("Thông báo", "Danh sách lời nhắc", onClick = onNotifications)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = Color(0xFFD64200))
        ) {
            Icon(painterResource(R.drawable.ic_figma_sign_out), null)
            Spacer(Modifier.width(8.dp))
            Text(if (user == null) "Thoát chế độ khách" else "Đăng xuất", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(18.dp))
    }
    if (showLanguageInfo) AlertDialog(
        onDismissRequest = { showLanguageInfo = false },
        title = { Text("Ngôn ngữ") },
        text = { Text("Ứng dụng hiện hỗ trợ tiếng Việt.") },
        confirmButton = { TextButton(onClick = { showLanguageInfo = false }) { Text("Đóng") } }
    )
}

@Composable
private fun ThemePreview(theme: String, selected: Boolean) {
    val shape = RoundedCornerShape(14.dp)
    val light = Color(0xFFF5F5F7)
    val dark = Color.Black
    val split = theme == "auto"
    val darkPreview = theme == "dark"
    val panel = if (split) Brush.horizontalGradient(.5f to light, .5f to dark) else SolidColor(if (darkPreview) dark else light)
    Column(
        Modifier.fillMaxWidth().height(84.dp).clip(shape).background(panel)
            .border(2.dp, if (selected) Blue else RowDivider, shape).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.fillMaxWidth(.58f).height(8.dp).clip(CircleShape)
            .background(if (darkPreview) Color(0xFF48484A) else Color(0xFFD1D1D6)))
        val row = if (split) Brush.horizontalGradient(.5f to Color.White, .5f to Color(0xFF2C2C2E))
            else SolidColor(if (darkPreview) Color(0xFF2C2C2E) else Color.White)
        repeat(2) { Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(6.dp)).background(row)) }
    }
}

@Composable
private fun SectionCaption(text: String, top: Dp = 20.dp) {
    Text(text, color = Muted, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = .5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = top, bottom = 14.dp))
}

@Composable
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        SettingsToggle(title, checked, onChange)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun FontScaleControl(value: Float, onChange: (Float) -> Unit) {
    Slider(
        value = value, onValueChange = onChange, valueRange = .85f..1.2f,
        modifier = Modifier.width(110.dp).height(28.dp).padding(horizontal = 10.dp)
            .semantics { contentDescription = "Cỡ chữ" },
        thumb = { Box(Modifier.size(18.dp).shadow(3.dp, CircleShape).background(Color.White, CircleShape)) },
        track = {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(RowDivider)) {
                Box(Modifier.fillMaxWidth(((value - .85f) / .35f).coerceIn(0f, 1f)).fillMaxHeight().background(Blue))
            }
        }
    )
}

@Composable
private fun SettingRow(title: String, subtitle: String, onClick: () -> Unit, valueAtEnd: Boolean = false) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 15.sp)
            if (!valueAtEnd && subtitle.isNotBlank()) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        if (valueAtEnd) Text(subtitle, Modifier.padding(start = 6.dp, end = 6.dp), color = Muted, fontSize = 15.sp)
        Icon(painterResource(R.drawable.ic_figma_profile_chevron), null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun PushTestControl(
    state: PushTokenState,
    onRequest: () -> Unit,
    onCopied: (Boolean) -> Unit,
    onLeave: () -> Unit
) {
    val clipboard = LocalClipboard.current
    DisposableEffect(Unit) { onDispose { onLeave() } }
    LaunchedEffect(state.pendingCopy) {
        val token = state.pendingCopy ?: return@LaunchedEffect
        try {
            val clip = ClipData.newPlainText("Mã FCM kiểm thử", token)
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
            clipboard.setClipEntry(ClipEntry(clip))
            onCopied(true)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onCopied(false)
        }
    }
    SettingRow("Mã FCM kiểm thử", state.status, onClick = onRequest)
}
