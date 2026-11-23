package com.example.uthsmarttasks.notifications

import android.content.Context
import com.example.uthsmarttasks.model.Task

interface ReminderScheduler {
    fun useAccount(uid: String?)
    fun sync(tasks: List<Task>, enabled: Boolean)
    fun dailySummary(enabled: Boolean)
}

class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {
    override fun useAccount(uid: String?) = TaskReminder.useAccount(context, uid)
    override fun sync(tasks: List<Task>, enabled: Boolean) = TaskReminder.sync(context, tasks, enabled)
    override fun dailySummary(enabled: Boolean) = TaskReminder.scheduleDailySummary(context, enabled)
}
