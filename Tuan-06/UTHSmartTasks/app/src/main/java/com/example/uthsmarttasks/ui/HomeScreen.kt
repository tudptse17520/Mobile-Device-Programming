package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.viewmodel.HomeTaskUiState
import com.example.uthsmarttasks.viewmodel.TaskFilter

@Composable
internal fun HomeScreen(
    state: HomeTaskUiState, hasUnreadNotifications: Boolean, displayName: String?, onTask: (Int) -> Unit,
    onDone: (Task) -> Unit, onRefresh: () -> Unit, onNotifications: () -> Unit,
    onProfile: () -> Unit, onCategory: (TaskFilter) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(topAfterStatusBar(60.dp)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(PaleBlue).semantics { contentDescription = "Hồ sơ của bạn" }.clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
                Text(displayName?.trim()?.split(Regex("\\s+"))?.takeLast(2)?.mapNotNull { it.firstOrNull()?.uppercase() }?.joinToString("") ?: "K", color = if (MaterialTheme.colorScheme.background == Color.Black) Color(0xFF9DB5FF) else Color(0xFF1F4FD1), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(state.dateLabel, color = Muted, fontSize = 14.sp, lineHeight = 18.sp)
                val shortName = displayName?.trim()?.split(Regex("\\s+"))?.takeLast(2)?.joinToString(" ")?.takeIf { it.isNotEmpty() }
                Text("Chào ${shortName ?: "bạn"}!", fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            val bellSurface = MaterialTheme.colorScheme.surface
            Box(Modifier.size(44.dp).clip(CircleShape).background(bellSurface)
                .clickable(role = Role.Button, onClick = onNotifications), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_figma_bell), "Thông báo", tint = Ink, modifier = Modifier.size(22.dp))
                if (hasUnreadNotifications) {
                    val badge = RoundedCornerShape(4.dp)
                    Box(Modifier.align(Alignment.TopEnd).offset(x = (-11).dp, y = 10.dp).size(12.dp)
                        .background(Color(0xFFE5484D), badge).border(2.dp, bellSurface, badge))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (state.showSkeleton) {
            HomeSummarySkeleton()
        } else {
            HomeProgressCard(state)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CategorySummary("Học tập", state.studyLeft, R.drawable.ic_figma_study_category, PaleBlue, Modifier.weight(1f).clickable { onCategory(TaskFilter.STUDY) })
                CategorySummary("Cuộc sống", state.lifeLeft, R.drawable.ic_figma_home_category, if (MaterialTheme.colorScheme.background == Color.Black) Color(0xFF3D2614) else Color(0xFFFFEBD9), Modifier.weight(1f).clickable { onCategory(TaskFilter.LIFE) })
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Việc hôm nay", fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = Ink)
            Text(if (state.loading && !state.showSkeleton) "Đang tải…" else "Xem tất cả", Modifier.clickable(role = Role.Button, onClick = onRefresh), color = LinkBlue, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        if (state.showSkeleton) {
            TaskRowsSkeleton(Modifier.padding(top = 16.dp), count = 3)
        } else {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.today.forEach { task -> HomeTaskRow(task, onClick = { onTask(task.id) }, onDone = { onDone(task) }) }
            }
            if (state.today.isEmpty() && !state.loading) {
                Text("Hôm nay chưa có việc nào. Bấm + để thêm nhé.", color = Muted, modifier = Modifier.padding(vertical = 18.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun HomeProgressCard(state: HomeTaskUiState) {
    val percent = state.progress
    Card(modifier = Modifier.fillMaxWidth().heightIn(min = 121.dp), colors = CardDefaults.cardColors(containerColor = Blue), shape = RoundedCornerShape(22.dp)) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tiến độ hôm nay", color = Color.White.copy(alpha = .9f), fontSize = 14.sp, lineHeight = 18.sp)
                Text("${state.doneToday}/${state.today.size} việc", color = Color.White, fontSize = 26.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold)
                Text(state.encouragement, color = Color.White.copy(alpha = .9f), fontSize = 14.sp, lineHeight = 18.sp)
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val thickness = 8.dp.toPx()
                    val corner = Offset(thickness / 2, thickness / 2)
                    val diameter = Size(size.width - thickness, size.height - thickness)
                    val stroke = Stroke(thickness)
                    drawArc(Color.White.copy(alpha = .28f), -90f, 360f, false, corner, diameter, style = stroke)
                    drawArc(Color.White, -90f, percent * 3.6f, false, corner, diameter, style = stroke)
                }
                Text("$percent%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun CategorySummary(title: String, remaining: Int, icon: Int, background: Color, modifier: Modifier = Modifier) {
    Card(modifier.heightIn(min = 123.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(background), contentAlignment = Alignment.Center) {
                val tint = if (MaterialTheme.colorScheme.background != Color.Black) Color.Unspecified
                    else if (icon == R.drawable.ic_figma_study_category) Color(0xFF9DB5FF) else Color(0xFFFFB27A)
                Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp)
            Text("$remaining việc còn lại", color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HomeTaskRow(task: Task, onClick: () -> Unit, onDone: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.heightIn(min = 66.dp).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TaskCompletionControl(task.done, onDone)
            Column(Modifier.weight(1f)) {
                Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (task.done) Color(0xFF8A8A8E) else Ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryTag(task.category)
                    Spacer(Modifier.width(7.dp))
                    Text(task.time, color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
            Icon(painterResource(R.drawable.ic_figma_chevron_right), null, tint = Color(0xFFA1A1A6), modifier = Modifier.size(18.dp))
        }
    }
}
