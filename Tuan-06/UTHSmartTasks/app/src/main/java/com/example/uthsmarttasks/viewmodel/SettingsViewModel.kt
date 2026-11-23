package com.example.uthsmarttasks.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.example.uthsmarttasks.data.PushTokenRepository
import com.example.uthsmarttasks.data.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PushTokenState(
    val status: String = "Sao chép",
    val pendingCopy: String? = null
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val pushTokens: PushTokenRepository
) : ViewModel() {
    val settings = repository.settings
    private val _pushToken = MutableStateFlow(PushTokenState())
    val pushToken = _pushToken.asStateFlow()
    private var tokenRequest: Job? = null

    fun setTheme(id: String) = repository.setTheme(id)
    fun setAccent(id: String) = repository.setAccent(id)
    fun setFontScale(scale: Float) = repository.setFontScale(scale)
    fun setReminders(enabled: Boolean) = repository.setReminders(enabled)
    fun setNotificationSound(enabled: Boolean) = repository.setNotificationSound(enabled)
    fun setDailySummary(enabled: Boolean) = repository.setDailySummary(enabled)

    fun requestPushToken() {
        if (tokenRequest?.isActive == true || _pushToken.value.pendingCopy != null) return
        _pushToken.value = PushTokenState("Đang lấy mã…")
        tokenRequest = viewModelScope.launch {
            try {
                _pushToken.value = PushTokenState("Đang lấy mã…", pushTokens.getToken())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _pushToken.value = PushTokenState("Lấy mã thất bại")
            }
        }
    }

    fun finishCopy(success: Boolean) {
        _pushToken.value = PushTokenState(if (success) "Đã sao chép" else "Lấy mã thất bại")
    }

    fun leavePushTokenControl() {
        tokenRequest?.cancel()
        _pushToken.value = PushTokenState()
    }

    companion object {
        fun factory(repository: SettingsRepository) = viewModelFactory {
            initializer { SettingsViewModel(repository, PushTokenRepository()) }
        }
    }
}
