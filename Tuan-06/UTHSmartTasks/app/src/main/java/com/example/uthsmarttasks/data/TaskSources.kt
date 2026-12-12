package com.example.uthsmarttasks.data

import com.example.uthsmarttasks.model.CreateTaskRequest
import com.example.uthsmarttasks.model.PatchTaskRequest
import com.example.uthsmarttasks.model.SampleTasks
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.model.applyTo
import com.example.uthsmarttasks.network.CloudTasks
import com.example.uthsmarttasks.network.SyncDiagnostics
import com.example.uthsmarttasks.network.TaskRepository
import com.google.android.gms.tasks.Task as FirebaseOperation
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.random.Random

enum class TaskSourceMode { TRY_APPS, DEMO, FIRESTORE }

sealed interface TaskSourceUpdate {
    data class Snapshot(val tasks: List<Task>, val pending: Boolean, val cached: Boolean) : TaskSourceUpdate
    data class ReadFailed(val permissionDenied: Boolean) : TaskSourceUpdate
    data object WriteFailed : TaskSourceUpdate
}

interface TaskSource {
    val mode: TaskSourceMode
    val snapshot: List<Task>
    fun updates(): Flow<TaskSourceUpdate> = emptyFlow()
    suspend fun restoreCache() {}
    suspend fun refresh() {}
    suspend fun refreshTask(id: Int) {}
    suspend fun create(request: CreateTaskRequest): Int
    suspend fun patch(task: Task, request: PatchTaskRequest)
    suspend fun delete(task: Task)
}

class TaskSources internal constructor(
    private val tryApps: TaskRepository,
    private val useDemo: Boolean,
    val accountUids: Flow<String?> = flowOf(null),
    val currentUid: () -> String? = { null },
    private val database: GuestTaskDao?,
    private val signedInSource: (String) -> TaskSource = { FirestoreTaskSource(it) }
) {
    constructor(
        tryApps: TaskRepository,
        useDemo: Boolean,
        accountUids: Flow<String?> = flowOf(null),
        currentUid: () -> String? = { null },
        signedInSource: (String) -> TaskSource = { FirestoreTaskSource(it) }
    ) : this(tryApps, useDemo, accountUids, currentUid, null, signedInSource)

    fun forAccount(uid: String?): TaskSource = when {
        uid != null -> signedInSource(uid)
        useDemo -> DemoTaskSource(database)
        else -> TryAppsTaskSource(tryApps)
    }
}

private class TryAppsTaskSource(private val repository: TaskRepository) : TaskSource {
    override val mode = TaskSourceMode.TRY_APPS
    override val snapshot: List<Task> get() = repository.snapshot()
    override suspend fun restoreCache() = repository.restoreCache()
    override suspend fun refresh() { repository.loadTasks() }
    override suspend fun refreshTask(id: Int) { repository.loadTask(id) }
    override suspend fun create(request: CreateTaskRequest) = repository.create(request).id
    override suspend fun patch(task: Task, request: PatchTaskRequest) { repository.patch(task.id, request) }
    override suspend fun delete(task: Task) { repository.delete(task.id) }
}

private class DemoTaskSource(private val database: GuestTaskDao?) : TaskSource {
    override val mode = TaskSourceMode.DEMO
    override var snapshot: List<Task> = if (database == null) SampleTasks.items else emptyList()
        private set

    override suspend fun refresh() {
        if (database != null) snapshot = database.loadDemo()
    }

    override suspend fun create(request: CreateTaskRequest): Int {
        val id = (snapshot.maxOfOrNull { it.id } ?: 0) + 1
        val task = request.toTask(id)
        database?.save(GuestTaskRow(GuestTaskRow.DEMO, task))
        snapshot = snapshot + task
        return id
    }

    override suspend fun patch(task: Task, request: PatchTaskRequest) {
        val current = snapshot.firstOrNull { it.id == task.id } ?: return
        val updated = request.applyTo(current)
        database?.save(GuestTaskRow(GuestTaskRow.DEMO, updated))
        snapshot = snapshot.map { if (it.id == task.id) updated else it }
    }

    override suspend fun delete(task: Task) {
        database?.delete(GuestTaskRow.DEMO, task.id)
        snapshot = snapshot.filterNot { it.id == task.id }
    }
}

internal class FirestoreTaskSource(private val cloud: CloudTasks) : TaskSource {
    constructor(uid: String) : this(CloudTasks(uid))
    private val writeFailures = Channel<TaskSourceUpdate.WriteFailed>(Channel.BUFFERED)
    override val mode = TaskSourceMode.FIRESTORE
    override var snapshot: List<Task> = emptyList()
        private set

    override fun updates(): Flow<TaskSourceUpdate> = merge(watchTasks(), writeFailures.receiveAsFlow())

    private fun watchTasks() = callbackFlow {
        val listener = cloud.observe(onTasks = { tasks, pending, cached ->
            snapshot = tasks
            trySend(TaskSourceUpdate.Snapshot(tasks, pending, cached))
        }, onError = { error ->
            SyncDiagnostics.report("read", error)
            val denied = (error as? FirebaseFirestoreException)?.code ==
                FirebaseFirestoreException.Code.PERMISSION_DENIED
            if (denied) snapshot = emptyList()
            trySend(TaskSourceUpdate.ReadFailed(denied))
        })
        awaitClose { listener.remove() }
    }

    override suspend fun create(request: CreateTaskRequest): Int {
        val id = generateSequence { Random.nextInt(1, Int.MAX_VALUE) }.first { id -> snapshot.none { it.id == id } }
        val task = request.toTask(id)
        observeWrite(cloud.create(task), "create")
        snapshot = snapshot + task
        return id
    }

    override suspend fun patch(task: Task, request: PatchTaskRequest) {
        observeWrite(cloud.patch(task.id, request), "update")
        snapshot = snapshot.map { if (it.id == task.id) request.applyTo(it) else it }
    }

    override suspend fun delete(task: Task) {
        observeWrite(cloud.delete(task.id), "delete")
        snapshot = snapshot.filterNot { it.id == task.id }
    }

    private fun observeWrite(operation: FirebaseOperation<Void>, action: String) {
        operation.addOnFailureListener { error ->
            SyncDiagnostics.report(action, error)
            writeFailures.trySend(TaskSourceUpdate.WriteFailed)
        }
    }
}

private fun CreateTaskRequest.toTask(id: Int) = Task(id, title, note, category, date, time, priority, remind)
