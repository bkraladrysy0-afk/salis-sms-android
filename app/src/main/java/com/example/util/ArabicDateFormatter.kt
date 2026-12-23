package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ArabicDateFormatter {

    private val timeFormat = SimpleDateFormat("h:mm a", Locale("ar"))
    private val dateFormat = SimpleDateFormat("d/M", Locale.US)
    private val fullDateFormat = SimpleDateFormat("d MMM yyyy • h:mm a", Locale("ar"))

    fun formatConversationTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        if (diff in 0 until 60_000L) return "الآن"
        if (diff in 60_000L until 3_600_000L) return "منذ ${diff / 60_000L} د"

        val nowCal = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { timeInMillis = timestamp }

        if (nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
        ) {
            return timeFormat.format(Date(timestamp))
        }

        nowCal.add(Calendar.DAY_OF_YEAR, -1)
        if (nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
        ) {
            return "أمس"
        }

        return dateFormat.format(Date(timestamp))
    }

    fun formatMessageTime(timestamp: Long): String = timeFormat.format(Date(timestamp))

    fun formatFullDateTime(timestamp: Long): String = fullDateFormat.format(Date(timestamp))

    fun formatUnreadSubtitle(count: Int): String = when {
        count <= 0 -> "كل الرسائل مقروءة"
        count == 1 -> "رسالة واحدة غير مقروءة"
        count == 2 -> "رسالتان غير مقروءتين"
        count in 3..10 -> "$count رسائل غير مقروءة"
        else -> "$count رسالة غير مقروءة"
    }

    fun formatAvatarInitial(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "؟"
        val first = trimmed.first()
        return if (first.isLetter()) first.uppercaseChar().toString() else "#"
    }
}
