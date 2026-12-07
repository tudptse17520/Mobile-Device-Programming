package com.example.uthsmarttasks.network

import com.example.uthsmarttasks.data.GuestTaskDao
import com.example.uthsmarttasks.data.GuestTaskRow
import com.example.uthsmarttasks.data.GuestTaskRow.Companion.TRY_APPS
import com.example.uthsmarttasks.model.*
import com.google.gson.Gson
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response
import java.io.IOException

class TaskApiException(message: String, val status: Int) : IOException(message)

fun Response<*>.requireSuccess() {
    if (isSuccessful) return
    val message = runCatching {
        Gson().fromJson(errorBody()?.string(), ApiError::class.java)?.message?.takeIf { it.isNotBlank() }
    }.getOrNull()
    throw TaskApiException(message ?: "Yêu cầu không thành công (HTTP ${code()}). Vui lòng thử lại.", code())
}

private data class ApiError(val message: String?)

class TaskRepository internal constructor(private val api: TaskApi, private val database: GuestTaskDao?) {
    constructor(api: TaskApi) : this(api, null)

    private val mutex = Mutex()
    private var rows = emptyMap<Int, GuestTaskRow>()
    private var cacheLoaded = database == null

    internal suspend fun restoreCache() = mutex.withLock { readCache() }

    private suspend fun readCache() {
        if (database != null) rows = database.load(TRY_APPS).associateBy { it.task.id }
        cacheLoaded = true
    }

    suspend fun loadTasks(): List<Task> = mutex.withLock {
        if (!cacheLoaded) readCache()
        val response = api.getTasks()
        response.requireSuccess()
        val server = response.body() ?: throw IOException("API không trả danh sách công việc.")
        val localChanges = rows.filterValues { it.editedLocally }
        val serverRows = server.asSequence().distinctBy { it.id }.filterNot { it.id in localChanges }
            .map { GuestTaskRow(TRY_APPS, it) }.toList()
        // TryApps always returns sample data. Keep edits and deletions over the sample.
        database?.replaceServerRows(serverRows)
        rows = serverRows.associateBy { it.task.id } + localChanges
        snapshot()
    }

    suspend fun loadTask(id: Int): Task = mutex.withLock {
        if (!cacheLoaded) readCache()
        val current = rows[id]
        if (current?.deleted == true) throw TaskApiException("Không tìm thấy công việc.", 404)
        // Still issue GET for existing server tasks, but don't overwrite successful local writes.
        if (current?.remoteId != null) return@withLock current.task
        val response = api.getTask(id)
        response.requireSuccess()
        val sample = response.body() ?: throw IOException("API không trả chi tiết công việc.")
        if (current?.editedLocally == true) return@withLock current.task
        val task = (if (sample.id == id) sample else current?.task)
            ?: throw IOException("Response API không khớp mã công việc.")
        save(GuestTaskRow(TRY_APPS, task))
        task
    }

    suspend fun create(request: CreateTaskRequest): Task = mutex.withLock {
        if (!cacheLoaded) readCache()
        val response = api.createTask(request)
        response.requireSuccess()
        val sample = response.body() ?: throw IOException("API không trả công việc vừa tạo.")
        val id = if (sample.id in rows) generateSequence(-1) { it - 1 }.first { it !in rows } else sample.id
        val task = Task(id, request.title, request.note, request.category, request.date,
            request.time, request.priority, request.remind)
        save(GuestTaskRow(TRY_APPS, task, editedLocally = true, remoteId = sample.id))
        task
    }

    suspend fun patch(id: Int, request: PatchTaskRequest): Task = mutex.withLock {
        if (!cacheLoaded) readCache()
        val current = findTask(id)
        val response = api.updateTask(current.remoteId ?: id, request)
        response.requireSuccess()
        // The request path identifies the task; the fixed response may contain a different ID.
        val task = request.applyTo(current.task)
        save(current.copy(task = task, editedLocally = true))
        task
    }

    suspend fun delete(id: Int) = mutex.withLock {
        if (!cacheLoaded) readCache()
        val current = findTask(id)
        val response = api.deleteTask(current.remoteId ?: id)
        response.requireSuccess()
        save(current.copy(editedLocally = true, deleted = true))
    }

    private fun findTask(id: Int) = rows[id]?.takeUnless { it.deleted }
        ?: throw IOException("Không tìm thấy công việc.")

    private suspend fun save(row: GuestTaskRow) {
        database?.save(row)
        rows = rows + (row.task.id to row)
    }

    fun snapshot(): List<Task> = rows.values.asSequence()
        .filterNot { it.deleted }.map { it.task }
        .sortedWith(compareBy<Task> { it.date }.thenBy { it.time }).toList()
}
