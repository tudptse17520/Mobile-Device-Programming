package com.example.uthsmarttasks

import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uthsmarttasks.data.SettingsRepository
import com.example.uthsmarttasks.data.TaskSource
import com.example.uthsmarttasks.data.TaskSourceMode
import com.example.uthsmarttasks.data.TaskSourceUpdate
import com.example.uthsmarttasks.data.TaskSources
import com.example.uthsmarttasks.model.CreateTaskRequest
import com.example.uthsmarttasks.model.PatchTaskRequest
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.network.ApiClient
import com.example.uthsmarttasks.network.TaskRepository
import com.example.uthsmarttasks.notifications.ReminderScheduler
import com.example.uthsmarttasks.viewmodel.TaskViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class TaskSessionTest {
    @Test fun switchingAccountsDoesNotApplyPendingResultsFromAnOldSource() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val uid = MutableStateFlow<String?>(null)
        val first = FakeCloud()
        val second = FakeCloud()
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setResponseCode(500)
                .setBody("""{"message":"Old guest request"}""").setBodyDelay(2, TimeUnit.SECONDS))
            val repository = TaskRepository(ApiClient.create(server.url("/").toString()))
            val sources = TaskSources(repository, false, uid, { uid.value }) {
                if (it == "first-account") first else second
            }
            lateinit var vm: TaskViewModel
            instrumentation.runOnMainSync {
                vm = TaskViewModel(sources, SettingsRepository(instrumentation.targetContext), NoReminders)
                vm.enableCloudSync()
                vm.startGuestSession()
            }
            try {
                assertEquals("/tasks", server.takeRequest(5, TimeUnit.SECONDS)?.path)
                uid.value = "first-account"
                first.emit(Task(1, "First account"))
                runBlocking { withTimeout(8_000) { vm.uiState.first { it.tasks.singleOrNull()?.id == 1 } } }

                uid.value = "second-account"
                second.emit(Task(2, "Second account"))
                runBlocking { withTimeout(8_000) { vm.uiState.first { it.tasks.singleOrNull()?.id == 2 } } }
                first.emit(Task(3, "Outdated snapshot"))
                first.events.tryEmit(TaskSourceUpdate.WriteFailed)
                instrumentation.waitForIdleSync()
                assertEquals("second-account", vm.uiState.value.cloudUid)
                assertEquals(listOf(2), vm.uiState.value.tasks.map { it.id })
                assertNull(vm.uiState.value.message)

                uid.value = null
                runBlocking { withTimeout(8_000) { vm.uiState.first { it.cloudUid == null } } }
                assertEquals(emptyList<Task>(), vm.uiState.value.tasks)
            } finally {
                instrumentation.runOnMainSync { vm.viewModelScope.cancel() }
            }
        }
    }

    private class FakeCloud : TaskSource {
        override val mode = TaskSourceMode.FIRESTORE
        override val snapshot = emptyList<Task>()
        val events = MutableSharedFlow<TaskSourceUpdate>(replay = 1)
        override fun updates() = events
        fun emit(task: Task) { events.tryEmit(TaskSourceUpdate.Snapshot(listOf(task), pending = false, cached = false)) }
        override suspend fun create(request: CreateTaskRequest): Int = error("Unexpected create")
        override suspend fun patch(task: Task, request: PatchTaskRequest) = error("Unexpected patch")
        override suspend fun delete(task: Task) = error("Unexpected delete")
    }

    private object NoReminders : ReminderScheduler {
        override fun useAccount(uid: String?) = Unit
        override fun sync(tasks: List<Task>, enabled: Boolean) = Unit
        override fun dailySummary(enabled: Boolean) = Unit
    }
}
