package com.example.uthsmarttasks.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class NotificationPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("uth_notifications", Context.MODE_PRIVATE)
    private val revision = MutableStateFlow(0L)
    internal val changes = revision.asStateFlow()

    fun readKeys(uid: String?): Set<String> =
        preferences.getStringSet(readKey(uid), emptySet()).orEmpty().toSet()

    fun markRead(uid: String?, keys: Set<String>) {
        if (keys.isEmpty()) return
        val current = readKeys(uid)
        if (current.containsAll(keys)) return
        preferences.edit().putStringSet(readKey(uid), current + keys).apply()
        revision.update { it + 1 }
    }

    val permissionRequested: Boolean
        get() = preferences.getBoolean("permission_requested", false)

    fun recordPermissionRequest() {
        preferences.edit().putBoolean("permission_requested", true).apply()
    }

    private fun readKey(uid: String?) = uid?.let { "read_$it" } ?: "read"
}
