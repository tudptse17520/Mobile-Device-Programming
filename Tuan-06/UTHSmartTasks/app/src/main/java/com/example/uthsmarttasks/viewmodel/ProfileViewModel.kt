package com.example.uthsmarttasks.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.uthsmarttasks.auth.repository.AvatarRepository
import com.example.uthsmarttasks.auth.repository.AvatarStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AvatarUiState(
    val uid: String? = null,
    val picture: Bitmap? = null,
    val canEdit: Boolean = false,
    val busy: Boolean = false,
    val errorMessage: String? = null
)

data class ProfileTaskSummary(val completed: String = "–", val syncStatus: String? = null)

class ProfileViewModel(
    private val tasks: StateFlow<TaskUiState>,
    private val avatars: AvatarRepository
) : ViewModel() {
    private val _avatar = MutableStateFlow(AvatarUiState())
    val avatar = _avatar.asStateFlow()
    val taskSummary = tasks.map { state ->
        ProfileTaskSummary(
            if (state.taskListLoadFailed) "–" else state.tasks.count { it.done }.toString(),
            state.syncStatus
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileTaskSummary())

    private var request: Job? = null
    private var requestVersion = 0

    fun showAvatar(uid: String?) {
        clearAvatar()
        if (uid == null || !avatars.isAvailable || uid != tasks.value.cloudUid) return
        updateAvatar(uid, "Không tải được ảnh từ Storage Emulator.") { avatars.load(uid) }
    }

    fun selectAvatar(uid: String, uri: Uri) {
        if (!_avatar.value.canEdit || _avatar.value.busy || uid != tasks.value.cloudUid) return
        updateAvatar(uid, "Không lưu được ảnh. Kiểm tra Storage Emulator rồi thử lại.") {
            avatars.upload(uid, uri)
        }
    }

    fun clearAvatar() {
        requestVersion++
        request?.cancel()
        _avatar.value = AvatarUiState()
    }

    private fun updateAvatar(uid: String, errorMessage: String, load: suspend () -> Bitmap?) {
        val version = ++requestVersion
        val previous = _avatar.value.picture
        _avatar.value = AvatarUiState(uid, previous, canEdit = true, busy = true)
        request = viewModelScope.launch {
            val result = try {
                AvatarUiState(uid, load(), canEdit = true)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                AvatarUiState(uid, previous, canEdit = true, errorMessage = errorMessage)
            }
            if (version == requestVersion && uid == tasks.value.cloudUid) _avatar.value = result
        }
    }

    companion object {
        fun factory(tasks: StateFlow<TaskUiState>, context: Context) = viewModelFactory {
            initializer { ProfileViewModel(tasks, AvatarStorage(context.applicationContext)) }
        }
    }
}
