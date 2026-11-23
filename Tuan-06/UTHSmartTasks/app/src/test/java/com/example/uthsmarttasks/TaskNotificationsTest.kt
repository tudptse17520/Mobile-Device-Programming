package com.example.uthsmarttasks

import com.example.uthsmarttasks.model.Task
import com.example.uthsmarttasks.viewmodel.NotificationKind
import com.example.uthsmarttasks.viewmodel.taskNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TaskNotificationsTest {
    @Test fun notificationTypesKeepExistingReadKeys() {
        val now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh")).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 24, 10, 0)
        }
        val today = "2026-11-24"
        val tasks = listOf(
            Task(1, "Sắp đến hạn", date = today, time = "11:00", remind = true),
            Task(2, "Quá hạn", date = today, time = "08:00"),
            Task(3, "Xong", date = today, time = "09:00", done = true),
            Task(4, "Không nhắc", date = today, time = "12:00"),
            Task(5, "Không có ngày")
        )
        val items = taskNotifications(tasks, setOf("1:$today:11:00", "2:$today:08:00:Đã quá hạn"), now)

        assertEquals(listOf(NotificationKind.OVERDUE, NotificationKind.COMPLETED, NotificationKind.REMINDER), items.map { it.kind })
        assertFalse(items.first().unread)
        assertTrue(items[1].unread)
        assertFalse(items.last().unread)
        assertEquals(listOf("08:00", "09:00", "11:00"), items.map { it.timeLabel })
    }
}
