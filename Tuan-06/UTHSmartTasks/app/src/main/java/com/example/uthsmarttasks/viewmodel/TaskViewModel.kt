package com.example.uthsmarttasks.viewmodel

import android.content.Context
import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.example.uthsmarttasks.BuildConfig
import com.example.uthsmarttasks.auth.repository.AuthRepository
import com.example.uthsmarttasks.data.SettingsRepository
import com.example.uthsmarttasks.data.GuestTaskDatabase
import com.example.uthsmarttasks.data.TaskSource
import com.example.uthsmarttasks.data.TaskSourceMode
import com.example.uthsmarttasks.data.TaskSourceUpdate
import com.example.uthsmarttasks.data.TaskSources
import com.example.uthsmarttasks.model.CreateTaskRequest
import com.example.uthsmarttasks.model.PatchTaskRequest
import com.example.uthsmarttasks.model.Subtask
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.model.changesFrom
import com.example.uthsmarttasks.network.ApiClient
import com.example.uthsmarttasks.network.TaskRepository
import com.example.uthsmarttasks.network.TaskApiException
import com.example.uthsmarttasks.notifications.AndroidReminderScheduler
import com.example.uthsmarttasks.notifications.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TaskOperation { LOAD_LIST, LOAD_DETAIL, WRITE }

data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val operation: TaskOperation? = null,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val taskListLoadFailed: Boolean = false,
    val cloudUid: String? = null,
    val syncStatus: String? = null,
    val demoMode: Boolean = false
) {
    val loading: Boolean get() = operation != null
    val showListSkeleton: Boolean get() = operation == TaskOperation.LOAD_LIST && tasks.isEmpty()
}

class TaskViewModel(
    private val sources: TaskSources,
    val settingsRepository: SettingsRepository,
    private val reminders: ReminderScheduler,
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {
    private var source = sources.forAccount(null)
    private val _uiState = MutableStateFlow(initialState(null))
    val uiState = _uiState.asStateFlow()
    private val clock = MutableStateFlow(Calendar.getInstance())
    private val listQuery = savedState.getStateFlow(LIST_QUERY, "")
    private val listFilter = MutableStateFlow(
        TaskFilter.entries.firstOrNull { it.name == savedState.get<String>(LIST_FILTER) } ?: TaskFilter.ALL
    )
    val home = combine(uiState, clock, ::homeTasks)
        .stateIn(viewModelScope, SharingStarted.Eagerly, homeTasks(uiState.value, clock.value))
    val list = combine(uiState, listQuery, listFilter, ::taskList)
        .stateIn(viewModelScope, SharingStarted.Eagerly, taskList(uiState.value, listQuery.value, listFilter.value))
    private val _taskForm = MutableStateFlow(
        savedState.get<Bundle>(FORM_KEY)?.let(TaskFormState::restore) ?: TaskFormState()
    )
    val taskForm = _taskForm.asStateFlow()
    private var formVersion = 0
    private var sourceVersion = 0
    private var accountJob: Job? = null
    private var observerJob: Job? = null
    private var operationJob: Job? = null
    private var guestSessionStarted = false

    init {
        viewModelScope.launch { settingsRepository.observeAppearance() }
        var previous = settingsRepository.settings.value
        reminders.dailySummary(previous.dailySummary)
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                if (settings.remindersEnabled != previous.remindersEnabled) scheduleReminders()
                if (settings.dailySummary != previous.dailySummary) reminders.dailySummary(settings.dailySummary)
                previous = settings
            }
        }
    }

    private fun initialState(uid: String?): TaskUiState {
        val demo = source.mode == TaskSourceMode.DEMO
        return TaskUiState(tasks = if (demo) source.snapshot else emptyList(), cloudUid = uid, demoMode = demo)
    }

    fun enableCloudSync() {
        if (accountJob != null) return
        switchAccount(sources.currentUid())
        accountJob = viewModelScope.launch {
            sources.accountUids.collect { uid ->
                if (_uiState.value.cloudUid != uid) switchAccount(uid)
            }
        }
    }

    private fun switchAccount(uid: String?) {
        if (sourceVersion > 0) closeTaskForm()
        sourceVersion++
        guestSessionStarted = false
        operationJob?.cancel()
        observerJob?.cancel()
        source = sources.forAccount(uid)
        reminders.useAccount(uid)
        _uiState.value = initialState(uid)
        reminders.dailySummary(settingsRepository.settings.value.dailySummary)
        if (source.mode == TaskSourceMode.FIRESTORE) observeCloud()
    }

    fun startGuestSession() {
        if (guestSessionStarted || source.mode == TaskSourceMode.FIRESTORE || sources.currentUid() != null) return
        guestSessionStarted = true
        loadTasks()
    }

    private fun observeCloud() {
        observerJob?.cancel()
        val active = source
        _uiState.update { it.copy(operation = TaskOperation.LOAD_LIST, syncStatus = "Đang tải…") }
        observerJob = viewModelScope.launch {
            active.updates().collect { update ->
                if (active === source && accountMatches()) applyCloudUpdate(update)
            }
        }
    }

    private fun applyCloudUpdate(update: TaskSourceUpdate) {
        _uiState.update { state ->
            when (update) {
                is TaskSourceUpdate.Snapshot -> state.copy(
                    tasks = update.tasks, operation = null, taskListLoadFailed = false,
                    syncStatus = when {
                        update.pending -> "Đang đồng bộ…"
                        update.cached -> "Dữ liệu trên máy"
                        else -> "Đã đồng bộ"
                    }
                )
                is TaskSourceUpdate.ReadFailed -> state.copy(
                    tasks = if (update.permissionDenied) emptyList() else state.tasks,
                    operation = null, taskListLoadFailed = true, syncStatus = "Chưa đồng bộ",
                    message = if (update.permissionDenied) "Firestore chưa cho phép tài khoản đọc công việc."
                    else "Không tải được công việc từ Firestore. Vui lòng thử lại.",
                    messageIsError = true
                )
                TaskSourceUpdate.WriteFailed -> state.copy(
                    syncStatus = "Chưa đồng bộ",
                    message = "Không lưu được thay đổi lên Firestore. Vui lòng thử lại.",
                    messageIsError = true
                )
            }
        }
        if (update != TaskSourceUpdate.WriteFailed) scheduleReminders()
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    fun refreshDate() {
        clock.value = Calendar.getInstance()
    }

    fun showTasks(filter: TaskFilter) {
        savedState[LIST_FILTER] = filter.name
        listFilter.value = filter
    }

    fun searchTasks(query: String) {
        savedState[LIST_QUERY] = query
    }

    fun detail(task: Task) = TaskDetailUiState(
        task,
        "${formatTaskDate(task.date, clock.value)}, ${task.time}",
        if (task.remind) "Trước 15 phút" else "Tắt",
        task.subtasks.count { it.done }
    )

    private fun accountMatches(): Boolean =
        accountJob == null || sources.currentUid() == _uiState.value.cloudUid

    fun loadTask(id: Int, onMissing: () -> Unit = {}) {
        if (source.mode != TaskSourceMode.TRY_APPS) return
        runOperation(null, operation = TaskOperation.LOAD_DETAIL, onMissing = onMissing) { refreshTask(id) }
    }

    fun loadTasks() {
        if (_uiState.value.loading) return
        when (source.mode) {
            TaskSourceMode.FIRESTORE -> observeCloud()
            TaskSourceMode.DEMO -> runOperation(null, operation = TaskOperation.LOAD_LIST) { refresh() }
            TaskSourceMode.TRY_APPS -> runOperation(null, operation = TaskOperation.LOAD_LIST) {
                restoreCache()
                if (this === source && accountMatches() && snapshot.isNotEmpty()) {
                    _uiState.update { it.copy(tasks = snapshot) }
                    scheduleReminders()
                }
                refresh()
            }
        }
    }

    fun loadTasksOnListEntry() {
        if (source.mode == TaskSourceMode.TRY_APPS) loadTasks()
    }

    fun toggleDone(task: Task) {
        val current = currentTask(task)
        patch(current, PatchTaskRequest(done = !current.done),
            if (current.done) "Đã đánh dấu chưa xong" else "Tuyệt, đã xong một việc!")
    }

    fun openTaskForm(task: Task? = null) {
        formVersion++
        setTaskForm(TaskFormState.forTask(task))
    }

    fun closeTaskForm() {
        formVersion++
        savedState.remove<Bundle>(FORM_KEY)
    }

    fun editTaskForm(update: (CreateTaskRequest) -> CreateTaskRequest) {
        val form = _taskForm.value
        setTaskForm(form.copy(draft = update(form.draft)))
    }

    fun chooseTaskDate(daysFromToday: Int) {
        val date = taskDateFromToday(daysFromToday)
        editTaskForm { it.copy(date = date) }
    }

    private fun setTaskForm(form: TaskFormState) {
        savedState[FORM_KEY] = form.toSavedState()
        _taskForm.value = form
    }

    fun saveTaskForm(onSuccess: (Int) -> Unit) {
        val form = _taskForm.value
        if (!form.canSave || _uiState.value.loading) return
        val draft = form.draft
        val request = draft.copy(title = draft.title.trim(), note = draft.note.trim())
        val currentFormVersion = formVersion
        val currentSourceVersion = sourceVersion
        val onSaved: (Int) -> Unit = { id ->
            if (formVersion == currentFormVersion && sourceVersion == currentSourceVersion && accountMatches()) {
                closeTaskForm()
                onSuccess(id)
            }
        }
        if (form.taskId == null) {
            createTask(request, onSaved)
        } else {
            val task = _uiState.value.tasks.firstOrNull { it.id == form.taskId }
            if (task == null) {
                _uiState.update { it.copy(message = "Không tìm thấy công việc cần sửa.", messageIsError = true) }
                return
            }
            updateTask(task, request) { onSaved(task.id) }
        }
    }

    fun createTask(request: CreateTaskRequest, onSuccess: (Int) -> Unit = {}) {
        if (_uiState.value.loading) return
        if (source.mode == TaskSourceMode.FIRESTORE && _uiState.value.taskListLoadFailed) {
            _uiState.update {
                it.copy(message = "Hãy tải lại công việc từ Firestore trước khi thêm.", messageIsError = true)
            }
            return
        }
        runOperation("Đã thêm công việc", onSuccess = onSuccess) { create(request) }
    }

    fun updateTask(task: Task, request: CreateTaskRequest, onSuccess: () -> Unit = {}) {
        val current = currentTask(task)
        val changes = request.changesFrom(current)
        if (changes == PatchTaskRequest()) { onSuccess(); return }
        patch(current, changes, "Đã lưu thay đổi", onSuccess)
    }

    private fun currentTask(task: Task) = _uiState.value.tasks.firstOrNull { it.id == task.id } ?: task

    fun addSubtask(task: Task, title: String) {
        if (title.isBlank()) return
        val current = currentTask(task)
        patch(current, PatchTaskRequest(subtasks = current.subtasks + Subtask(title.trim())), "Đã thêm việc nhỏ")
    }

    fun toggleSubtask(task: Task, index: Int) {
        val current = currentTask(task)
        patch(current, PatchTaskRequest(subtasks = current.subtasks.mapIndexed { i, item ->
            if (i == index) item.copy(done = !item.done) else item
        }), "Đã cập nhật việc nhỏ")
    }

    fun editSubtask(task: Task, index: Int, title: String) {
        if (title.isBlank()) return
        val current = currentTask(task)
        patch(current, PatchTaskRequest(subtasks = current.subtasks.mapIndexed { i, item ->
            if (i == index) item.copy(title = title.trim()) else item
        }), "Đã cập nhật việc nhỏ")
    }

    fun deleteSubtask(task: Task, index: Int) {
        val current = currentTask(task)
        patch(current, PatchTaskRequest(subtasks = current.subtasks.filterIndexed { i, _ -> i != index }), "Đã xóa việc nhỏ")
    }

    private fun patch(task: Task, request: PatchTaskRequest, message: String, onSuccess: () -> Unit = {}) {
        if (!canChangeTask(task)) return
        runOperation(message, onSuccess = { onSuccess() }) { patch(task, request) }
    }

    fun deleteTask(task: Task, onSuccess: () -> Unit = {}) {
        if (!canChangeTask(task)) return
        runOperation("Đã xóa công việc", onSuccess = { onSuccess() }) { delete(task) }
    }

    private fun canChangeTask(task: Task): Boolean {
        if (_uiState.value.loading) return false
        return source.mode != TaskSourceMode.FIRESTORE ||
            (!_uiState.value.taskListLoadFailed && _uiState.value.tasks.any { it.id == task.id })
    }

    private fun scheduleReminders() {
        reminders.sync(_uiState.value.tasks, settingsRepository.settings.value.remindersEnabled)
    }

    private fun <T> runOperation(
        successMessage: String?,
        onMissing: () -> Unit = {},
        operation: TaskOperation = TaskOperation.WRITE,
        onSuccess: (T) -> Unit = {},
        action: suspend TaskSource.() -> T
    ) {
        if (_uiState.value.loading || !accountMatches()) return
        val active = source
        val version = sourceVersion
        val guest = active.mode != TaskSourceMode.FIRESTORE
        val isTaskListLoad = operation == TaskOperation.LOAD_LIST
        if (guest) _uiState.update { it.copy(operation = operation, message = null, messageIsError = false) }
        operationJob = viewModelScope.launch {
            val result = try {
                active.action()
            } catch (error: CancellationException) {
                if (version == sourceVersion && guest) _uiState.update { it.copy(operation = null) }
                throw error
            } catch (error: Exception) {
                if (version == sourceVersion && accountMatches()) {
                    val apiError = error as? TaskApiException
                    _uiState.update {
                        it.copy(
                            operation = null,
                            message = apiError?.message ?: if (active.mode == TaskSourceMode.DEMO) {
                                "Không thể đọc hoặc lưu công việc trên máy. Vui lòng thử lại."
                            } else {
                                "Không thể kết nối hoặc đọc dữ liệu API. Vui lòng thử lại."
                            },
                            messageIsError = true,
                            taskListLoadFailed = isTaskListLoad || it.taskListLoadFailed
                        )
                    }
                    if (apiError?.status == 404) onMissing()
                }
                return@launch
            }
            if (version != sourceVersion || !accountMatches()) return@launch
            _uiState.update { state ->
                if (active.mode == TaskSourceMode.FIRESTORE) {
                    state.copy(tasks = active.snapshot, syncStatus = "Đang đồng bộ…")
                } else {
                    state.copy(
                        tasks = active.snapshot, operation = null, message = successMessage, messageIsError = false,
                        taskListLoadFailed = if (isTaskListLoad) false else state.taskListLoadFailed
                    )
                }
            }
            scheduleReminders()
            onSuccess(result)
        }
    }

    companion object {
        private const val FORM_KEY = "task-form"
        private const val LIST_QUERY = "task-list-query"
        private const val LIST_FILTER = "task-list-filter"

        fun factory(context: Context) = viewModelFactory {
            val application = context.applicationContext
            val auth = AuthRepository()
            initializer {
                val database = GuestTaskDatabase.get(application).tasks()
                TaskViewModel(
                    TaskSources(
                        TaskRepository(ApiClient.taskApi, database), BuildConfig.MOCK_API_TOKEN.isBlank(),
                        auth.accountUids(), { auth.currentUser?.uid }, database
                    ),
                    SettingsRepository(application),
                    AndroidReminderScheduler(application),
                    createSavedStateHandle()
                )
            }
        }
    }
}
