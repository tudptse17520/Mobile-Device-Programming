package com.example.uthsmarttasks

import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uthsmarttasks.data.GuestTaskDatabase
import com.example.uthsmarttasks.data.SettingsRepository
import com.example.uthsmarttasks.data.TaskSource
import com.example.uthsmarttasks.data.TaskSources
import com.example.uthsmarttasks.data.appearanceMigration
import com.example.uthsmarttasks.model.CreateTaskRequest
import com.example.uthsmarttasks.model.PatchTaskRequest
import com.example.uthsmarttasks.model.Subtask
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.network.ApiClient
import com.example.uthsmarttasks.network.TaskApiException
import com.example.uthsmarttasks.network.TaskRepository
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class LocalStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun migratesAppearanceAndKeepsReminderPreferences() = runBlocking {
        val prefix = "storage-test-${UUID.randomUUID()}-"
        val fixture = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences(prefix + name, mode)
        }
        val legacy = fixture.getSharedPreferences("uth_todo_settings", Context.MODE_PRIVATE)
        val file = File(context.cacheDir, "$prefix.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val first = SettingsRepository(fixture, PreferenceDataStoreFactory.create(
            migrations = listOf(appearanceMigration(fixture)), scope = firstScope
        ) { file })
        legacy.edit().putString("theme", "dark").putString("accent", "green")
            .putFloat("font_scale", 1.1f).putBoolean("reminders", false).commit()
        val reading = launch { first.observeAppearance() }
        try {
            val migrated = withTimeout(5_000) { first.settings.first { it.themeId == "dark" } }
            assertEquals("green", migrated.accentId)
            assertEquals(1.1f, migrated.fontScale, 0.001f)
            assertFalse(legacy.contains("theme"))
            assertFalse(legacy.getBoolean("reminders", true))
            first.setTheme("auto")
            first.setAccent("purple")
            first.setFontScale(1.2f)
            reading.cancelAndJoin()
            firstScope.coroutineContext.job.cancelAndJoin()

            val reopened = SettingsRepository(fixture, PreferenceDataStoreFactory.create(
                migrations = listOf(appearanceMigration(fixture)), scope = secondScope
            ) { file })
            val afterRestart = launch { reopened.observeAppearance() }
            try {
                val restored = withTimeout(5_000) { reopened.settings.first { it.themeId == "auto" } }
                assertEquals("purple", restored.accentId)
                assertEquals(1.2f, restored.fontScale, 0.001f)
                assertFalse(restored.remindersEnabled)
                reopened.setReminders(true)
                assertEquals("auto", reopened.settings.value.themeId)
                assertTrue(legacy.getBoolean("reminders", false))
            } finally {
                afterRestart.cancelAndJoin()
            }
        } finally {
            reading.cancelAndJoin()
            firstScope.coroutineContext.job.cancelAndJoin()
            secondScope.coroutineContext.job.cancelAndJoin()
            file.delete()
            context.deleteSharedPreferences(prefix + "uth_todo_settings")
        }
        Unit
    }

    @Test fun demoTasksAndSubtasksSurviveDatabaseReopen() = runBlocking {
        val name = "demo-storage-${UUID.randomUUID()}.db"
        val subtasks = listOf(Subtask("Đọc đề", true), Subtask("Nộp bài"))
        try {
            val (id, deletedId) = withDatabase(name) { db ->
                val source = demo(db)
                source.refresh()
                val original = source.snapshot.first()
                source.delete(original)
                val createdId = source.create(CreateTaskRequest("Bài thực hành Room"))
                source.patch(source.snapshot.first { it.id == createdId }, PatchTaskRequest(done = true, subtasks = subtasks))
                createdId to original.id
            }
            withDatabase(name) { db ->
                val source = demo(db)
                source.refresh()
                val task = source.snapshot.first { it.id == id }
                assertEquals("Bài thực hành Room", task.title)
                assertTrue(task.done)
                assertEquals(subtasks, task.subtasks)
                assertFalse(source.snapshot.any { it.id == deletedId })
                source.snapshot.forEach { source.delete(it) }
            }
            withDatabase(name) { db ->
                val source = demo(db)
                source.refresh()
                assertTrue(source.snapshot.isEmpty())
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test fun tryAppsKeepsCachedTasksAndLocalChangesAcrossReopen() = runBlocking {
        val name = "try-apps-storage-${UUID.randomUUID()}.db"
        val server = MockWebServer()
        server.start()
        val api = ApiClient.create(server.url("/").toString())
        val original = Task(7, "Việc trên TryApps")
        val cached = Task(8, "Việc giữ lại khi mất mạng")
        val gson = Gson()
        fun sample() = MockResponse().setBody(gson.toJson(listOf(original, cached)))
        try {
            val createdId = withDatabase(name) { db ->
                val repo = TaskRepository(api, db.tasks())
                server.enqueue(sample())
                repo.loadTasks()
                server.enqueue(MockResponse().setResponseCode(201).setBody(gson.toJson(original)))
                val created = repo.create(CreateTaskRequest("Việc của khách"))
                assertTrue(created.id < 0)
                server.enqueue(MockResponse().setResponseCode(204))
                repo.delete(original.id)
                created.id
            }
            withDatabase(name) { db ->
                val repo = TaskRepository(api, db.tasks())
                repo.restoreCache()
                assertEquals(setOf(createdId, cached.id), repo.snapshot().map { it.id }.toSet())
                server.enqueue(MockResponse().setResponseCode(500).setBody("{}"))
                try {
                    repo.loadTasks()
                    fail("Expected HTTP 500")
                } catch (error: TaskApiException) {
                    assertEquals(500, error.status)
                    assertEquals(setOf(createdId, cached.id), repo.snapshot().map { it.id }.toSet())
                }
                server.enqueue(sample())
                assertEquals(setOf(createdId, cached.id), repo.loadTasks().map { it.id }.toSet())
                server.enqueue(MockResponse().setBody(gson.toJson(original)))
                assertTrue(repo.patch(createdId, PatchTaskRequest(done = true)).done)
                val requests = List(6) { server.takeRequest(2, TimeUnit.SECONDS) }
                assertEquals("PATCH", requests.last()?.method)
                assertEquals("/tasks/7", requests.last()?.path)
            }
        } finally {
            server.shutdown()
            context.deleteDatabase(name)
        }
        Unit
    }

    private fun demo(db: GuestTaskDatabase): TaskSource =
        TaskSources(TaskRepository(ApiClient.taskApi), useDemo = true, database = db.tasks()).forAccount(null)

    private suspend fun <T> withDatabase(name: String, block: suspend (GuestTaskDatabase) -> T): T {
        val database = Room.databaseBuilder(context, GuestTaskDatabase::class.java, name).build()
        try {
            return block(database)
        } finally {
            database.close()
        }
    }
}
