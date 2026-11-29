package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.viewmodel.NotificationItem
import com.example.uthsmarttasks.viewmodel.NotificationKind

@Composable
internal fun NotificationsScreen(
    items: List<NotificationItem>,
    onMarkRead: (Set<String>) -> Unit,
    onAddTask: () -> Unit,
    onReminderSettings: () -> Unit,
    onReplay: (() -> Unit)? = null,
    showSkeleton: Boolean = false
) {
    Column(
        Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = topAfterStatusBar(60.dp), bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Thông báo", Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (items.isNotEmpty()) {
                Box(
                    Modifier.heightIn(min = 42.dp).clickable(role = Role.Button) {
                        onMarkRead(items.map { it.key }.toSet())
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Đánh dấu đã đọc", color = Blue, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (showSkeleton) {
            TaskRowsSkeleton()
        } else if (items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyNotifications(onAddTask, onReminderSettings, onReplay)
            }
        } else {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        items.forEachIndexed { index, item ->
                            NotificationRow(item) { onMarkRead(setOf(item.key)) }
                            if (index != items.lastIndex) HorizontalDivider(color = RowDivider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotifications(onAddTask: () -> Unit, onReminderSettings: () -> Unit, onReplay: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(124.dp).background(PaleBlue, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(84.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_figma_notifications), null, tint = LinkBlue, modifier = Modifier.size(36.dp))
            }
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = (-12).dp, y = (-13).dp)
                    .size(36.dp).background(Color(0xFF2D8A53), CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_tryapps_completed), null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Chưa có thông báo nào", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("Khi có việc sắp đến hạn, quá hạn hoặc lời nhắc, bạn sẽ thấy chúng ở đây.",
            color = Muted, fontSize = 15.sp, lineHeight = 22.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAddTask, modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(painterResource(R.drawable.ic_figma_add), null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Thêm việc cần làm", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onReminderSettings) {
            Text("Cài đặt nhắc việc", color = LinkBlue, fontWeight = FontWeight.SemiBold)
        }
        if (onReplay != null) {
            TextButton(onClick = onReplay) { Text("Chạy lại demo", color = LinkBlue) }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background == Color.Black
    val (icon, iconBackground, iconTint) = when (item.kind) {
        NotificationKind.OVERDUE -> Triple(R.drawable.ic_tryapps_overdue, if (dark) Color(0xFF42201D) else Color(0xFFFDE7E7), if (dark) Color(0xFFFFA79C) else Color(0xFFB42318))
        NotificationKind.COMPLETED -> Triple(R.drawable.ic_tryapps_completed, if (dark) Color(0xFF17382D) else Color(0xFFDDF5EA), if (dark) Color(0xFF8FE0B9) else Color(0xFF0F7A4F))
        NotificationKind.REMINDER -> Triple(R.drawable.ic_tryapps_alarm, PaleBlue, if (dark) Color(0xFF9DB5FF) else Color(0xFF1F4FD1))
    }
    val unreadBackground = if (dark) Color(0xFF182136) else Color(0xFFF5F8FF)
    Row(
        Modifier.fillMaxWidth().background(if (item.unread) unreadBackground else MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).background(iconBackground, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Text(item.title, Modifier.weight(1f), color = Ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = if (item.unread) FontWeight.Bold else FontWeight.Medium)
                Text(item.timeLabel, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Text(item.summary, color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (item.unread) Box(Modifier.padding(top = 6.dp).size(8.dp).background(Blue, CircleShape).semantics { contentDescription = "Chưa đọc" })
    }
}
