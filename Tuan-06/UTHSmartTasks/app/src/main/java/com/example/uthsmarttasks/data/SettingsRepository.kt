package com.example.uthsmarttasks.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit as editDataStore
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import java.io.IOException

private const val SETTINGS_FILE = "uth_todo_settings"
private val themeKey = stringPreferencesKey("theme")
private val accentKey = stringPreferencesKey("accent")
private val fontKey = floatPreferencesKey("font_scale")

internal fun appearanceMigration(context: Context) =
    SharedPreferencesMigration(context, SETTINGS_FILE, setOf(themeKey.name, accentKey.name, fontKey.name))

private val Context.appearanceStore by preferencesDataStore(
    name = "uth_appearance",
    produceMigrations = { listOf(appearanceMigration(it)) }
)

data class TodoSettings(
    val themeId: String = "light",
    val accentId: String = "blue",
    val fontScale: Float = 1f,
    val remindersEnabled: Boolean = true,
    val notificationSound: Boolean = true,
    val dailySummary: Boolean = false
)

class SettingsRepository(
    context: Context,
    private val appearance: DataStore<Preferences> = context.applicationContext.appearanceStore
) {
    private val preferences = preferences(context)
    private val _settings = MutableStateFlow(read(preferences))
    val settings = _settings.asStateFlow()

    internal suspend fun observeAppearance() {
        appearance.data.retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            Log.w("TodoSettings", "Không đọc được cài đặt giao diện.", error)
            delay(1_000)
            true
        }.collect { values ->
            _settings.update {
                it.copy(
                    themeId = values[themeKey] ?: "light",
                    accentId = values[accentKey] ?: "blue",
                    fontScale = values[fontKey] ?: 1f
                )
            }
        }
    }

    suspend fun setTheme(id: String) {
        if (id in setOf("light", "dark", "auto")) appearance.editDataStore { it[themeKey] = id }
    }

    suspend fun setAccent(id: String) {
        if (id in setOf("blue", "green", "orange", "purple")) appearance.editDataStore { it[accentKey] = id }
    }

    suspend fun setFontScale(scale: Float) {
        appearance.editDataStore { it[fontKey] = scale.coerceIn(.85f, 1.2f) }
    }

    fun setReminders(enabled: Boolean) = update { putBoolean("reminders", enabled) }

    fun setNotificationSound(enabled: Boolean) = update { putBoolean("notification_sound", enabled) }

    fun setDailySummary(enabled: Boolean) = update { putBoolean("daily_summary", enabled) }

    private fun update(change: SharedPreferences.Editor.() -> Unit) {
        preferences.edit(action = change)
        val flags = read(preferences)
        _settings.update {
            it.copy(
                remindersEnabled = flags.remindersEnabled,
                notificationSound = flags.notificationSound,
                dailySummary = flags.dailySummary
            )
        }
    }

    companion object {
        private fun preferences(context: Context) =
            context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)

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
