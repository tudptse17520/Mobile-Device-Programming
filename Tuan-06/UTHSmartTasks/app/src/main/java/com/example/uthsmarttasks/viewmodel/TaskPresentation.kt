package com.example.uthsmarttasks.viewmodel

import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.model.tasksForToday
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class TaskFilter(val label: String, val category: String?) {
    ALL("Tất cả", null),
    STUDY("Học tập", "study"),
    LIFE("Cuộc sống", "life")
}

data class HomeTaskUiState(
    val dateLabel: String,
    val today: List<Task>,
    val doneToday: Int,
    val progress: Int,
    val encouragement: String,
    val studyLeft: Int,
    val lifeLeft: Int,
    val loading: Boolean,
    val hasTasks: Boolean
)

data class TaskListUiState(
    val query: String,
    val filter: TaskFilter,
    val pending: List<Task>,
    val completed: List<Task>,
    val totalPending: Int,
    val loading: Boolean,
    val hasTasks: Boolean
)

data class TaskDetailUiState(
    val task: Task,
    val deadline: String,
    val reminder: String,
    val completedSubtasks: Int
) {
    val subtaskProgress: Float
        get() = if (task.subtasks.isEmpty()) 0f else completedSubtasks.toFloat() / task.subtasks.size
}

internal fun homeTasks(state: TaskUiState, now: Calendar): HomeTaskUiState {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = now.timeZone }.format(now.time)
    val today = tasksForToday(state.tasks, date)
    val done = today.count { it.done }
    val progress = if (today.isEmpty()) 0 else done * 100 / today.size
    val locale = Locale.forLanguageTag("vi")
    val dateLabel = SimpleDateFormat("EEEE, d 'tháng' M", locale).apply {
        timeZone = now.timeZone
    }.format(now.time).replaceFirstChar { it.uppercase(locale) }
    val encouragement = when {
        progress == 100 -> "Xong hết rồi, nghỉ ngơi thôi!"
        progress >= 50 -> "Đã hơn nửa chặng, cố lên!"
        else -> "Bắt đầu từ việc nhỏ nhất nhé."
    }
    return HomeTaskUiState(
        dateLabel, today, done, progress, encouragement,
        studyLeft = state.tasks.count { it.category == "study" && !it.done },
        lifeLeft = state.tasks.count { it.category == "life" && !it.done },
        loading = state.loading,
        hasTasks = state.tasks.isNotEmpty()
    )
}

internal fun taskList(state: TaskUiState, query: String, filter: TaskFilter): TaskListUiState {
    val matches = state.tasks.filter { task ->
        (filter.category == null || task.category == filter.category) && task.title.contains(query, ignoreCase = true)
    }
    val (pending, completed) = matches.partition { !it.done }
    return TaskListUiState(
        query, filter, pending, completed, state.tasks.count { !it.done }, state.loading, state.tasks.isNotEmpty()
    )
}

internal fun formatTaskDate(date: String, today: Calendar = Calendar.getInstance()): String {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = today.timeZone }
    val value = runCatching { parser.parse(date) }.getOrNull() ?: return date
    val taskDay = (today.clone() as Calendar).apply { time = value }
    val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val sunday = (today.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, (Calendar.SUNDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7)
    }
    fun dayKey(calendar: Calendar) = parser.format(calendar.time)
    return when {
        dayKey(taskDay) == dayKey(today) -> "Hôm nay"
        dayKey(taskDay) == dayKey(tomorrow) -> "Ngày mai"
        taskDay.after(today) && dayKey(taskDay) <= dayKey(sunday) -> "Tuần này"
        else -> SimpleDateFormat("EEE, dd/MM", Locale.forLanguageTag("vi")).apply {
            timeZone = today.timeZone
        }.format(value)
    }
}
