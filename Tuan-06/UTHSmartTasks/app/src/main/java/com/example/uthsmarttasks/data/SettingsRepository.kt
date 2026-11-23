package com.example.uthsmarttasks.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TodoSettings(
    val themeId: String = "light",
    val accentId: String = "blue",
    val fontScale: Float = 1f,
    val remindersEnabled: Boolean = true,
    val notificationSound: Boolean = true,
    val dailySummary: Boolean = false
)

class SettingsRepository(context: Context) {
    private val preferences = preferences(context)
    private val _settings = MutableStateFlow(read(preferences))
    val settings = _settings.asStateFlow()

    fun setTheme(id: String) {
        if (id in setOf("light", "dark", "auto")) update { putString("theme", id) }
    }

    fun setAccent(id: String) {
        if (id in setOf("blue", "green", "orange", "purple")) update { putString("accent", id) }
    }

    fun setFontScale(scale: Float) = update { putFloat("font_scale", scale.coerceIn(.85f, 1.2f)) }

    fun setReminders(enabled: Boolean) = update { putBoolean("reminders", enabled) }

    fun setNotificationSound(enabled: Boolean) = update { putBoolean("notification_sound", enabled) }

    fun setDailySummary(enabled: Boolean) = update { putBoolean("daily_summary", enabled) }

    private fun update(change: SharedPreferences.Editor.() -> Unit) {
        preferences.edit(action = change)
        _settings.value = read(preferences)
    }

    companion object {
        private fun preferences(context: Context) =
            context.getSharedPreferences("uth_todo_settings", Context.MODE_PRIVATE)

        internal fun read(context: Context): TodoSettings = read(preferences(context))

        private fun read(prefs: SharedPreferences) = TodoSettings(
            themeId = prefs.getString("theme", "light") ?: "light",
            accentId = prefs.getString("accent", "blue") ?: "blue",
            fontScale = prefs.getFloat("font_scale", 1f),
            remindersEnabled = prefs.getBoolean("reminders", true),
            notificationSound = prefs.getBoolean("notification_sound", true),
            dailySummary = prefs.getBoolean("daily_summary", false)
        )
    }
}
