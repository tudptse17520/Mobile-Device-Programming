package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalFocusManager
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.model.Subtask
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.viewmodel.TaskDetailUiState

@Composable
internal fun DetailScreen(
    state: TaskDetailUiState,
    backLabel: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDone: (Task) -> Unit,
    onAddSubtask: (Task, String) -> Unit,
    onToggleSubtask: (Task, Int) -> Unit,
    onEditSubtask: (Task, Int, String) -> Unit,
    onDeleteSubtask: (Task, Int) -> Unit,
    onDelete: (Task) -> Unit
) {
    val task = state.task
    var confirmDelete by remember(task.id) { mutableStateOf(false) }
    var subtaskText by rememberSaveable(task.id) { mutableStateOf("") }
    var editingSubtask by remember(task.id) { mutableStateOf<Int?>(null) }
    var editedTitle by remember(task.id) { mutableStateOf("") }
    val focus = LocalFocusManager.current

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(top = topAfterStatusBar(56.dp))
    ) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(start = 18.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.height(44.dp).clickable(role = Role.Button, onClick = onBack),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_figma_back), null, tint = Blue, modifier = Modifier.size(22.dp))
                Text(backLabel, color = Blue, fontSize = 16.sp, letterSpacing = 0.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.height(44.dp).clickable(role = Role.Button, onClick = onEdit), contentAlignment = Alignment.Center) {
                Text("Sửa", color = Blue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryTag(task.category, expanded = true)
                PriorityTag(task.priority)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                task.title, color = Ink, fontSize = 26.sp, lineHeight = 34.sp,
                letterSpacing = (-0.3).sp, fontWeight = FontWeight.Bold,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
            )
            Spacer(Modifier.height(16.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    DetailValueRow(R.drawable.ic_figma_calendar, "Hạn chót", state.deadline)
                    HorizontalDivider(color = RowDivider)
                    DetailValueRow(R.drawable.ic_figma_reminder, "Nhắc nhở", state.reminder)
                    HorizontalDivider(color = RowDivider)
                    DetailValueRow(R.drawable.ic_figma_repeat, "Lặp lại", "Không")
                }
            }
            if (task.note.isNotBlank()) {
                Text("Ghi chú", Modifier.padding(top = 16.dp, bottom = 8.dp), color = Muted, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    val noteColor = if (MaterialTheme.colorScheme.background == Color.Black) Ink else Color(0xFF3A3A3C)
                    Text(task.note, Modifier.padding(horizontal = 16.dp, vertical = 14.dp), color = noteColor, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Việc nhỏ", Modifier.weight(1f), color = Muted, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("${state.completedSubtasks}/${task.subtasks.size}", color = Muted, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            if (task.subtasks.isNotEmpty()) {
                val track = if (MaterialTheme.colorScheme.background == Color.Black) SurfaceGray else Color(0xFFE5E5EA)
                Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(CircleShape).background(track)) {
                    Box(Modifier.fillMaxWidth(state.subtaskProgress).fillMaxHeight().clip(CircleShape).background(Blue))
                }
            } else {
                Text("Chưa có việc nhỏ nào. Chia nhỏ để dễ bắt đầu hơn.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    task.subtasks.forEachIndexed { index, subtask ->
                        DetailSubtaskRow(
                            subtask,
                            onToggle = { onToggleSubtask(task, index) },
                            onEdit = { editingSubtask = index; editedTitle = subtask.title },
                            onDelete = { onDeleteSubtask(task, index) }
                        )
                        HorizontalDivider(color = RowDivider)
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 16.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.ic_figma_subtask_add), null, tint = Blue, modifier = Modifier.size(20.dp))
                        BasicTextField(
                            value = subtaskText,
                            onValueChange = { subtaskText = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                            cursorBrush = SolidColor(Blue),
                            decorationBox = { inner ->
                                Box(Modifier.heightIn(min = 38.dp).padding(horizontal = 2.dp), contentAlignment = Alignment.CenterStart) {
                                    if (subtaskText.isEmpty()) Text("Thêm việc nhỏ", color = Color(0xFF757575), fontSize = 15.sp, letterSpacing = 0.sp)
                                    inner()
                                }
                            }
                        )
                        val canAdd = subtaskText.isNotBlank()
                        Box(
                            Modifier.height(44.dp).clickable(enabled = canAdd, role = Role.Button) {
                                onAddSubtask(task, subtaskText.trim())
                                subtaskText = ""
                                focus.clearFocus()
                            }.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Thêm", color = if (canAdd) Blue else Color(0xFF8A8A8E), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 15.dp, end = 25.dp, top = 42.dp, bottom = 12.dp)) {
            Button(
                onClick = { onDone(task) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Color.White)
            ) {
                Text(if (task.done) "Đánh dấu chưa hoàn thành" else "Đánh dấu hoàn thành", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.fillMaxWidth().height(44.dp).clickable(role = Role.Button) { confirmDelete = true },
                contentAlignment = Alignment.Center
            ) {
                Text("Xóa công việc", color = Color(0xFFC4321F), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Xóa việc này?") }, text = { Text("Không thể hoàn tác.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(task) }) { Text("Xóa") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Hủy") } }
    )
    editingSubtask?.let { index ->
        AlertDialog(
            onDismissRequest = { editingSubtask = null },
            title = { Text("Sửa việc nhỏ") },
            text = { OutlinedTextField(editedTitle, { editedTitle = it }, label = { Text("Tên việc") }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = editedTitle.isNotBlank(), onClick = {
                    onEditSubtask(task, index, editedTitle.trim())
                    editingSubtask = null
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { editingSubtask = null }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun DetailSubtaskRow(subtask: Subtask, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 11.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(width = 32.dp, height = 44.dp)
                .semantics { contentDescription = subtask.title }
                .toggleable(value = subtask.done, role = Role.Checkbox, onValueChange = { onToggle() }),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(6.dp)
            Box(
                Modifier.size(22.dp).then(
                    if (subtask.done) Modifier.background(Blue, shape)
                    else Modifier.border(2.dp, Color(0xFFC7C7CC), shape)
                ),
                contentAlignment = Alignment.Center
            ) {
                if (subtask.done) Icon(painterResource(R.drawable.ic_figma_subtask_check), null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
        Text(
            subtask.title, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 19.sp, letterSpacing = 0.sp,
            color = if (subtask.done) Color(0xFF8A8A8E) else Ink,
            textDecoration = if (subtask.done) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        DetailIconAction(R.drawable.ic_figma_edit, "Sửa việc nhỏ", Muted, onEdit)
        DetailIconAction(R.drawable.ic_figma_delete, "Xóa việc nhỏ", Color(0xFFC4321F), onDelete)
    }
}

@Composable
private fun DetailIconAction(icon: Int, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 40.dp, height = 44.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), description, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DetailValueRow(icon: Int, label: String, value: String) {
    val labelColor = if (MaterialTheme.colorScheme.background == Color.Black) Muted else Color(0xFF5C5C62)
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = Muted, modifier = Modifier.size(20.dp))
        Text(label, Modifier.weight(1f).padding(start = 12.dp), color = labelColor, fontSize = 15.sp, letterSpacing = 0.sp)
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
    }
}

@Composable
private fun PriorityTag(priority: String) {
    val label = when (priority) { "high" -> "Ưu tiên cao"; "low" -> "Ưu tiên thấp"; else -> "Ưu tiên vừa" }
    val dark = MaterialTheme.colorScheme.background == Color.Black
    val background = when (priority) {
        "high" -> if (dark) Color(0xFF42201D) else Color(0xFFFDE7E7)
        "low" -> if (dark) Color(0xFF17382D) else Color(0xFFDDF5EA)
        else -> SurfaceGray
    }
    val textColor = when (priority) {
        "high" -> if (dark) Color(0xFFFFA79C) else Color(0xFFB42318)
        "low" -> if (dark) Color(0xFF8FE0B9) else Color(0xFF0F7A4F)
        else -> Muted
    }
    Text(label, Modifier.clip(RoundedCornerShape(8.dp)).background(background).padding(horizontal = 10.dp, vertical = 4.dp),
        color = textColor, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun EmptyDetail(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Không tìm thấy công việc", color = Muted)
        TextButton(onClick = onBack) { Text("Quay lại") }
    }
}
