package com.example.uthsmarttasks

import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uthsmarttasks.data.SettingsRepository
import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.notifications.TaskReminder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderDeliveryTest {
    @Test fun deliversToAndroidWhenEnabledAndDeduplicatesAfterRestore() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(NotificationManagerCompat.from(app).areNotificationsEnabled())
        val fixturePrefix = "refactor-reminder-test-${SystemClock.elapsedRealtime()}-"
        val fixture = object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences(fixturePrefix + name, mode)
        }
        val id = Int.MIN_VALUE + 24_185
        val today = date(Date())
        val due = Date(System.currentTimeMillis() + 20 * 60_000)
        assumeTrue(date(due) == today)
        val time = SimpleDateFormat("HH:mm", Locale.US).format(due)
        val task = Task(id, "Nhắc việc kiểm thử", date = today, time = time, remind = true)
        val settings = SettingsRepository(fixture)
        val notifications = fixture.getSystemService(NotificationManager::class.java)

        try {
            TaskReminder.sync(fixture, listOf(task), enabled = true)
            settings.setReminders(false)
            TaskReminder.deliver(fixture, id, task.title, today, time)
            assertFalse(notifications.activeNotifications.any { it.id == id })

            settings.setReminders(true)
            TaskReminder.restore(fixture)
            assertTrue(SettingsRepository(fixture).settings.value.remindersEnabled)
            TaskReminder.deliver(fixture, id, task.title, today, time)
            assertTrue(waitUntil { notifications.activeNotifications.any { it.id == id } })

            notifications.cancel(id)
            assertTrue(waitUntil { notifications.activeNotifications.none { it.id == id } })
            TaskReminder.restore(fixture)
            TaskReminder.deliver(fixture, id, task.title, today, time)
            assertFalse(waitUntil { notifications.activeNotifications.any { it.id == id } })
        } finally {
            notifications.cancel(id)
            TaskReminder.sync(fixture, emptyList(), enabled = false)
            TaskReminder.restore(app)
            app.deleteSharedPreferences(fixturePrefix + "uth_todo_settings")
            app.deleteSharedPreferences(fixturePrefix + "uth_reminder_plan")
        }
    }

    private fun date(value: Date) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(value)

    private fun waitUntil(check: () -> Boolean): Boolean {
        val limit = SystemClock.elapsedRealtime() + 2_000
        do {
            if (check()) return true
            SystemClock.sleep(50)
        } while (SystemClock.elapsedRealtime() < limit)
        return false
    }
}
