package com.example.uthsmarttasks

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uthsmarttasks.auth.repository.AuthRepository
import com.example.uthsmarttasks.auth.repository.AvatarStorage
import com.example.uthsmarttasks.data.FirestoreTaskSource
import com.example.uthsmarttasks.data.SettingsRepository
import com.example.uthsmarttasks.data.TaskSources
import com.example.uthsmarttasks.model.CreateTaskRequest
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.network.ApiClient
import com.example.uthsmarttasks.network.CloudTasks
import com.example.uthsmarttasks.notifications.ReminderScheduler
import com.example.uthsmarttasks.viewmodel.ProfileViewModel
import com.example.uthsmarttasks.viewmodel.TaskViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class FirebaseEmulatorFlowTest {
    @Test fun accountTasksAndAvatarUseTheCurrentUser() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("firebaseEmulator") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val options = FirebaseOptions.Builder()
            .setApplicationId("1:100:android:1234567890")
            .setApiKey("local-emulator-test")
            .setProjectId("demo-uth-mvvm")
            .setStorageBucket("demo-uth-mvvm.appspot.com")
            .build()
        val app = FirebaseApp.initializeApp(context, options, "refactor-local-${SystemClock.elapsedRealtime()}")
        val auth = FirebaseAuth.getInstance(app).apply { useEmulator("10.0.2.2", 19099) }
        val firestore = FirebaseFirestore.getInstance(app).apply { useEmulator("10.0.2.2", 18080) }
        val storage = FirebaseStorage.getInstance(app).apply { useEmulator("10.0.2.2", 19199) }
        val accounts = AuthRepository(auth)
        val sources = TaskSources(ApiClient.taskRepository, true, accounts.accountUids(), { accounts.currentUser?.uid }) {
            FirestoreTaskSource(CloudTasks(it, firestore))
        }
        var testVm: TaskViewModel? = null
        var testProfile: ProfileViewModel? = null
        val fixture = File.createTempFile("mvvm-avatar", ".png", context.cacheDir)
        try {
            auth.signOut()
            instrumentation.runOnMainSync {
                testVm = TaskViewModel(sources, SettingsRepository(context), NoReminders).apply { enableCloudSync() }
            }
            val vm = checkNotNull(testVm)
            val uid = awaitStep("sign in") { checkNotNull(auth.signInAnonymously().await().user).uid }
            val opened = awaitStep("load account tasks") {
                vm.uiState.first { it.cloudUid == uid && (it.syncStatus == "Đã đồng bộ" || it.messageIsError) }
            }
            assertNull(opened.message)
            val tasks = firestore.collection("users").document(uid).collection("tasks")

            instrumentation.runOnMainSync { vm.createTask(CreateTaskRequest("Firebase MVVM test", date = "2099-11-24")) }
            val task = awaitStep("publish created task") {
                vm.uiState.first { it.tasks.size == 1 || it.messageIsError }
                    .also { assertNull(it.message) }
            }.tasks.single()
            val document = tasks.document(task.id.toString())
            awaitStep("acknowledge the create on the server") { firestore.waitForPendingWrites().await(); Unit }
            assertEquals(task.title, awaitStep("read created task from server") {
                checkNotNull(document.get(Source.SERVER).await().getString("title"))
            })
            awaitStep("show saved task as synced") {
                vm.uiState.first { it.tasks.size == 1 && it.syncStatus == "Đã đồng bộ" }
            }

            instrumentation.runOnMainSync { vm.toggleDone(task) }
            awaitStep("commit task completion") {
                vm.uiState.first {
                    (it.tasks.singleOrNull()?.done == true && it.syncStatus == "Đã đồng bộ") || it.messageIsError
                }.also { assertNull(it.message) }
            }
            assertEquals(true, awaitStep("read task completion from server") {
                checkNotNull(document.get(Source.SERVER).await().getBoolean("done"))
            })

            val bitmap = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.BLUE)
            fixture.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val avatars = AvatarStorage(context) { storage }
            instrumentation.runOnMainSync {
                testProfile = ProfileViewModel(vm.uiState, avatars).apply { showAvatar(uid) }
            }
            val profile = checkNotNull(testProfile)
            val initialAvatar = awaitStep("load initial avatar") { profile.avatar.first { it.uid == uid && !it.busy } }
            assertNull(initialAvatar.errorMessage)
            instrumentation.runOnMainSync { profile.selectAvatar(uid, Uri.fromFile(fixture)) }
            val uploaded = awaitStep("upload avatar") { profile.avatar.first { !it.busy } }
            assertNull(uploaded.errorMessage)
            assertNotNull(uploaded.picture)
            instrumentation.runOnMainSync { profile.showAvatar(uid) }
            val reloaded = awaitStep("reload avatar") { profile.avatar.first { it.uid == uid && !it.busy } }
            assertNull(reloaded.errorMessage)
            assertNotNull(reloaded.picture)

            instrumentation.runOnMainSync { vm.deleteTask(task) }
            awaitStep("commit task deletion") {
                vm.uiState.first { (it.tasks.isEmpty() && it.syncStatus == "Đã đồng bộ") || it.messageIsError }
                    .also { assertNull(it.message) }
            }
            assertEquals(false, awaitStep("verify server deletion") { document.get(Source.SERVER).await().exists() })
            auth.signOut()
            awaitStep("return to demo after sign out") { vm.uiState.first { it.cloudUid == null && it.demoMode } }
            instrumentation.runOnMainSync { profile.showAvatar(null) }
            assertEquals(null, profile.avatar.value.picture)
        } finally {
            instrumentation.runOnMainSync {
                testVm?.viewModelScope?.cancel()
                testProfile?.viewModelScope?.cancel()
            }
            auth.signOut()
            fixture.delete()
            app.delete()
        }
    }

    private suspend fun <T : Any> awaitStep(label: String, action: suspend () -> T): T =
        withTimeoutOrNull(15_000) { action() } ?: error("Firebase emulator timed out during $label")

    private object NoReminders : ReminderScheduler {
        override fun useAccount(uid: String?) = Unit
        override fun sync(tasks: List<Task>, enabled: Boolean) = Unit
        override fun dailySummary(enabled: Boolean) = Unit
    }
}
