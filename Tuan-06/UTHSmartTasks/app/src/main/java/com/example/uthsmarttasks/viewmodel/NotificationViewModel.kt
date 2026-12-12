package com.example.uthsmarttasks.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.example.uthsmarttasks.data.NotificationPreferences
import com.example.uthsmarttasks.model.Task
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class NotificationKind { REMINDER, OVERDUE, COMPLETED }

data class NotificationItem(
    val key: String,
    val kind: NotificationKind,
    val title: String,
    val summary: String,
    val timeLabel: String,
    val unread: Boolean = false
)

data class NotificationUiState(
    val accountUid: String? = null,
    val items: List<NotificationItem> = emptyList(),
    val showSkeleton: Boolean = false
) {
    val hasUnread: Boolean get() = items.any { it.unread }
}

class NotificationViewModel(
    private val tasks: StateFlow<TaskUiState>,
    private val preferences: NotificationPreferences
) : ViewModel() {
    private val clock = MutableStateFlow(Calendar.getInstance())
    val uiState: StateFlow<NotificationUiState> =
        combine(tasks, preferences.changes, clock) { taskState, _, now ->
            val uid = taskState.cloudUid
            NotificationUiState(
                accountUid = uid,
                items = taskNotifications(taskState.tasks, preferences.readKeys(uid), now),
                showSkeleton = taskState.showListSkeleton
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NotificationUiState())

    val permissionRequested: Boolean get() = preferences.permissionRequested

    fun recordPermissionRequest() = preferences.recordPermissionRequest()

    fun refreshTime() {
        clock.value = Calendar.getInstance()
    }

    fun markTaskNotificationsRead(accountUid: String?, keys: Set<String>) {
        if (tasks.value.cloudUid == accountUid) preferences.markRead(accountUid, keys)
    }

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications = _notifications.asStateFlow()
    private var clearDemo: Job? = null

    fun startDemoIfNeeded() {
        if (clearDemo == null) startDemo()
    }

    fun startDemo() {
        clearDemo?.cancel()
        _notifications.value = listOf(
            NotificationItem("due", NotificationKind.REMINDER, "Sắp đến hạn",
                "Ôn chương 3 – Cấu trúc dữ liệu lúc 14:00.", "13:45", unread = true),
            NotificationItem("overdue", NotificationKind.OVERDUE, "Đã quá hạn",
                "Bài đọc tham khảo môn Mạng máy tính chưa xong.", "10:10", unread = true),
            NotificationItem("done", NotificationKind.COMPLETED, "Làm tốt lắm!",
                "Bạn đã xong 2 việc trong sáng nay.", "11:30"),
            NotificationItem("reminder", NotificationKind.REMINDER, "Nhắc việc",
                "Họp nhóm đồ án trong tuần này.", "Hôm qua")
        )
        clearDemo = viewModelScope.launch {
            delay(10_000)
            _notifications.value = emptyList()
        }
    }

    fun markRead(keys: Set<String>) {
        _notifications.update { items ->
            items.map { if (it.key in keys) it.copy(unread = false) else it }
        }
    }

    companion object {
        fun factory(tasks: StateFlow<TaskUiState>, preferences: NotificationPreferences) = viewModelFactory {
            initializer { NotificationViewModel(tasks, preferences) }
        }
    }
}

internal fun taskNotifications(
    tasks: List<Task>,
    readKeys: Set<String>,
    now: Calendar
): List<NotificationItem> {
    val nowKey = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = now.timeZone }.format(now.time)
    return tasks.asSequence()
        .filter { it.date.isNotBlank() && (it.done || it.remind || "${it.date} ${it.time}" < nowKey) }
        .sortedWith(compareBy<Task> { it.date }.thenBy { it.time })
        .map { task ->
            val kind = when {
                task.done -> NotificationKind.COMPLETED
                "${task.date} ${task.time}" < nowKey -> NotificationKind.OVERDUE
                else -> NotificationKind.REMINDER
            }
            val (title, summary) = when (kind) {
                NotificationKind.COMPLETED -> "Làm tốt lắm!" to "Bạn đã hoàn thành ${task.title}."
                NotificationKind.OVERDUE -> "Đã quá hạn" to "${task.title} chưa xong."
                NotificationKind.REMINDER -> "Sắp đến hạn" to "${task.title} lúc ${task.time}."
            }
            val taskKey = "${task.id}:${task.date}:${task.time}"
            val key = when (kind) {
                NotificationKind.COMPLETED -> "$taskKey:Đã hoàn thành"
                NotificationKind.OVERDUE -> "$taskKey:Đã quá hạn"
                NotificationKind.REMINDER -> taskKey
            }
            val date = formatTaskDate(task.date, now)
            NotificationItem(key, kind, title, summary, if (date == "Hôm nay") task.time else date, unread = key !in readKeys)
        }.toList()
}
