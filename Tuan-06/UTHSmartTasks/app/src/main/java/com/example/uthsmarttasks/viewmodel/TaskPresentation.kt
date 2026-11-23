package com.example.uthsmarttasks.viewmodel

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal fun formatTaskDate(date: String, today: Calendar = Calendar.getInstance()): String {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = today.timeZone }
    val value = runCatching { parser.parse(date) }.getOrNull() ?: return date
    val taskDay = (today.clone() as Calendar).apply { time = value }
    val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val sunday = (today.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, (Calendar.SUNDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7)
    }
    fun dayKey(calendar: Calendar) = parser.format(calendar.time)
    return when {
        dayKey(taskDay) == dayKey(today) -> "Hôm nay"
        dayKey(taskDay) == dayKey(tomorrow) -> "Ngày mai"
        taskDay.after(today) && dayKey(taskDay) <= dayKey(sunday) -> "Tuần này"
        else -> SimpleDateFormat("EEE, dd/MM", Locale.forLanguageTag("vi")).apply {
            timeZone = today.timeZone
        }.format(value)
    }
}
