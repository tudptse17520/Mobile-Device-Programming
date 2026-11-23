package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.viewmodel.TaskListUiState
import com.example.uthsmarttasks.viewmodel.TaskFilter
import com.example.uthsmarttasks.viewmodel.formatTaskDate

@Composable
internal fun TaskListScreen(
    state: TaskListUiState,
    onTask: (Int) -> Unit,
    onDone: (Task) -> Unit,
    onFilter: (TaskFilter) -> Unit,
    onSearch: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(topAfterStatusBar(60.dp)))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Danh sách", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("${state.totalPending} việc chưa xong", color = Muted, fontSize = 14.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceGray).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_figma_search), null, tint = Muted, modifier = Modifier.size(18.dp))
            BasicTextField(
                state.query, onSearch, modifier = Modifier.weight(1f).padding(start = 8.dp),
                singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                decorationBox = { inner -> Box { if (state.query.isEmpty()) Text("Tìm công việc", color = Muted, style = MaterialTheme.typography.bodyMedium); inner() } }
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskFilter.entries.forEach { filter ->
                val selected = state.filter == filter
                val shape = RoundedCornerShape(18.dp)
                Box(Modifier.height(36.dp).clip(shape).background(if (selected) Ink else MaterialTheme.colorScheme.surface)
                    .then(if (selected) Modifier else Modifier.border(1.dp, Color(0xFFDCDCE0), shape))
                    .selectable(selected = selected, role = Role.Tab, onClick = { onFilter(filter) })
                    .padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(filter.label, color = if (selected) MaterialTheme.colorScheme.surface else Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (state.loading && state.hasTasks) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Blue)
        }
        if (state.loading && !state.hasTasks) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Blue)
            }
        } else if (state.pending.isEmpty() && state.completed.isEmpty()) {
            Text(
                "Không tìm thấy công việc nào.",
                color = Muted,
                modifier = Modifier.padding(top = 24.dp).weight(1f)
            )
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
            item { Text("CẦN LÀM", color = Muted, fontSize = 13.sp, letterSpacing = .5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)) }
            items(state.pending, key = { it.id }) { task -> TaskCard(task, onClick = { onTask(task.id) }, onDone = { onDone(task) }) }
            if (state.completed.isNotEmpty()) {
                item { Text("ĐÃ XONG", color = Muted, fontSize = 13.sp, letterSpacing = .5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                items(state.completed, key = { it.id }) { task -> TaskCard(task, onClick = { onTask(task.id) }, onDone = { onDone(task) }) }
            }
        }
    }
}

@Composable
private fun TaskCard(task: Task, onClick: () -> Unit, onDone: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.heightIn(min = if (task.done) 50.dp else 66.dp).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TaskCompletionControl(task.done, onDone)
            Column(Modifier.weight(1f)) {
                Text(task.title, color = if (task.done) Color(0xFF8A8A8E) else Ink, fontSize = 15.sp, lineHeight = 19.sp,
                    fontWeight = if (task.done) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!task.done) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryTag(task.category)
                        Spacer(Modifier.width(8.dp))
                        Text("${formatTaskDate(task.date)}, ${task.time}", color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
            if (!task.done) PriorityBadge(task.priority)
        }
    }
}

@Composable
internal fun TaskCompletionControl(done: Boolean, onToggle: () -> Unit) {
    Box(Modifier.size(26.dp).semantics { contentDescription = if (done) "Đánh dấu chưa hoàn thành" else "Đánh dấu hoàn thành" }
        .toggleable(value = done, role = Role.Checkbox, onValueChange = { onToggle() }), contentAlignment = Alignment.Center) {
        if (done) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Blue), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_figma_check), contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        } else {
            Box(Modifier.size(26.dp).border(2.dp, Color(0xFFC7C7CC), CircleShape))
        }
    }
}

@Composable
internal fun CategoryTag(category: String, expanded: Boolean = false) {
    val dark = MaterialTheme.colorScheme.background == Color.Black
    val study = category != "life"
    Text(if (study) "Học tập" else "Cuộc sống",
        Modifier.clip(RoundedCornerShape(if (expanded) 8.dp else 6.dp))
            .background(if (study) PaleBlue else if (dark) Color(0xFF3A2414) else Color(0xFFFFEBD9))
            .padding(horizontal = if (expanded) 10.dp else 8.dp, vertical = if (expanded) 4.dp else 2.dp),
        color = if (study) (if (dark) Color(0xFF9DB5FF) else Color(0xFF1F4FD1)) else (if (dark) Color(0xFFFFB16B) else Color(0xFFA24A08)),
        fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun PriorityBadge(priority: String) {
    if (priority == "high") Text("Gấp", Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFFDE7E7)).padding(horizontal = 7.dp, vertical = 3.dp), color = Color(0xFFB42318), style = MaterialTheme.typography.labelSmall)
}
