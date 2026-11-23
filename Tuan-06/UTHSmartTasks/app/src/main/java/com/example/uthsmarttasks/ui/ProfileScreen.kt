package com.example.uthsmarttasks.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.viewmodel.ProfileTaskSummary
import com.example.uthsmarttasks.viewmodel.AvatarUiState
import com.example.uthsmarttasks.auth.model.AuthUiState
import java.util.Calendar

@Composable
internal fun ProfileScreen(
    taskSummary: ProfileTaskSummary,
    authState: AuthUiState,
    avatar: AvatarUiState,
    onAvatarSelected: (Uri) -> Unit,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onUpdateName: (String) -> Unit,
    profileUpdating: Boolean,
    profileError: String?,
    onDismissProfileError: () -> Unit,
    onSync: () -> Unit,
    onSignOut: () -> Unit
) {
    val user = authState as? AuthUiState.Success
    var showEditName by rememberSaveable { mutableStateOf(false) }
    var showPrivacyInfo by remember { mutableStateOf(false) }
    var editedName by rememberSaveable(user?.displayName) { mutableStateOf(user?.displayName.orEmpty()) }
    Column(Modifier.fillMaxSize().padding(top = topAfterStatusBar(56.dp))) {
        Box(Modifier.fillMaxWidth().height(44.dp).padding(start = 18.dp, end = 20.dp)) {
            Row(
                Modifier.align(Alignment.CenterStart).height(44.dp).clickable(role = Role.Button, onClick = onBack),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(painterResource(R.drawable.ic_figma_back), null, tint = Blue, modifier = Modifier.size(22.dp))
                Text("Cài đặt", color = Blue, fontSize = 16.sp)
            }
            Text("Hồ sơ", Modifier.align(Alignment.Center), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Box(Modifier.align(Alignment.CenterEnd).height(44.dp).clickable(enabled = !profileUpdating, role = Role.Button) {
                if (user == null) onLogin() else { editedName = user.displayName.orEmpty(); showEditName = true }
            }, contentAlignment = Alignment.Center) {
                Text("Sửa", color = Blue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileAvatar(user?.displayName ?: "Khách", avatar, onAvatarSelected)
            Text(user?.displayName ?: "Khách", Modifier.padding(top = 4.dp), color = Ink, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
            Text(user?.email ?: "Chưa liên kết tài khoản", color = Muted, fontSize = 14.sp, lineHeight = 18.sp)
            if (user != null) {
                Row(Modifier.background(Color(0xFFDDF5EA), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(painterResource(R.drawable.ic_figma_linked), null, tint = Color(0xFF0F7A4F), modifier = Modifier.size(13.dp))
                    Text("Đã liên kết tài khoản Google", color = Color(0xFF0F7A4F), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(taskSummary.completed, "Việc đã xong", Modifier.weight(1f))
            StatCard("–", "Chuỗi liên tiếp", Modifier.weight(1f))
            StatCard("–", "Đúng hạn", Modifier.weight(1f))
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tuần này", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Text("Minh họa", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
                Row(Modifier.fillMaxWidth().height(107.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    val bars = listOf(54, 72, 36, 72, 54, 18, 18)
                    val days = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
                    bars.forEachIndexed { index, count ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(Modifier.width(26.dp).height(count.dp).clip(RoundedCornerShape(6.dp)).background(if (index == (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7) Blue else Color(0xFFE5E5EA)))
                            Text(days[index], color = Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                ProfileActionRow(R.drawable.ic_figma_profile_sync, "Đồng bộ dữ liệu", taskSummary.syncStatus ?: "Đồng bộ ngay", onSync)
                HorizontalDivider(color = RowDivider)
                ProfileActionRow(R.drawable.ic_figma_lock, "Quyền riêng tư", null) { showPrivacyInfo = true }
            }
        }
        if (user == null) {
            OutlinedButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("Liên kết Google") }
        }
        }
        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = Color(0xFFC4321F))
        ) {
            Icon(painterResource(R.drawable.ic_figma_sign_out), null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (user == null) "Thoát chế độ khách" else "Đăng xuất", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (profileError != null) AlertDialog(
        onDismissRequest = onDismissProfileError,
        title = { Text("Không cập nhật được hồ sơ") },
        text = { Text(profileError) },
        confirmButton = { TextButton(onClick = onDismissProfileError) { Text("Đóng") } }
    )
    if (showPrivacyInfo) AlertDialog(
        onDismissRequest = { showPrivacyInfo = false },
        title = { Text("Quyền riêng tư") },
        text = { Text(
            if (user != null) "Công việc được đồng bộ qua Firestore theo tài khoản Google của bạn."
            else "Chế độ khách dùng dữ liệu mẫu TryApps. Đăng nhập Google để có danh sách công việc đồng bộ."
        ) },
        confirmButton = { TextButton(onClick = { showPrivacyInfo = false }) { Text("Đóng") } }
    )
    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Sửa tên hiển thị") },
            text = { OutlinedTextField(editedName, { editedName = it }, label = { Text("Tên") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { if (editedName.isNotBlank()) onUpdateName(editedName); showEditName = false }) { Text("Lưu") } },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun ProfileAvatar(name: String, state: AvatarUiState, onSelect: (Uri) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSelect(uri)
    }

    Box {
        val image = state.picture
        if (image == null) Avatar(name, size = 88.dp)
        else Image(image.asImageBitmap(), "Ảnh đại diện", Modifier.size(88.dp).clip(CircleShape), contentScale = ContentScale.Crop)
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(36.dp)
                .background(Blue, CircleShape).border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                .then(if (state.canEdit) Modifier.clickable(enabled = !state.busy, role = Role.Button) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_figma_camera), if (state.canEdit) "Đổi ảnh đại diện" else null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
    }
    if (state.busy) Text("Đang xử lý ảnh…", color = Muted, style = MaterialTheme.typography.labelSmall)
    state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun ProfileActionRow(icon: Int, title: String, value: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp).clickable(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = Muted, modifier = Modifier.size(20.dp))
        Text(title, Modifier.weight(1f).padding(start = 12.dp), color = Ink, fontSize = 15.sp)
        if (value != null) Text(value, color = Muted, style = MaterialTheme.typography.bodySmall)
        else Icon(painterResource(R.drawable.ic_figma_profile_chevron), null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier.heightIn(min = 75.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp)
            Text(label, color = Muted, fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}
