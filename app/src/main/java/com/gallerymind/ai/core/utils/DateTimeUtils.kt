package com.gallerymind.ai.core.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateTimeUtils {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    val fullDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    val dayMonthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    val weekdayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
    val weekdayFullDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

    fun epochToLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun epochToLocalTime(epochMillis: Long): LocalTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()

    fun epochToLocalDateTime(epochMillis: Long): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()

    fun toEpochMillis(date: LocalDate, time: LocalTime = LocalTime.of(17, 0)): Long =
        LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()

    fun formatFullDate(epochMillis: Long): String =
        epochToLocalDate(epochMillis).format(fullDateFormatter)

    fun formatShortDate(epochMillis: Long): String =
        epochToLocalDate(epochMillis).format(shortDateFormatter)

    fun formatTime(epochMillis: Long): String =
        epochToLocalTime(epochMillis).format(timeFormatter)

    fun formatTime(time: LocalTime): String =
        time.format(timeFormatter)

    fun formatDateTimeSummary(epochMillis: Long): String {
        val dt = epochToLocalDateTime(epochMillis)
        return "${dt.toLocalDate().format(shortDateFormatter)}   •   ${dt.toLocalTime().format(timeFormatter)}"
    }

    fun formatRelativeDay(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val target = epochToLocalDate(epochMillis)
        val today = epochToLocalDate(nowMillis)
        val days = ChronoUnit.DAYS.between(today, target)
        return when (days) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            in 2L..6L -> "In $days days"
            in -6L..-2L -> "${-days} days ago"
            else -> target.format(dayMonthFormatter)
        }
    }

    fun formatGalleryGroupLabel(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val target = epochToLocalDate(epochMillis)
        val today = epochToLocalDate(nowMillis)
        val days = ChronoUnit.DAYS.between(target, today)
        return when (days) {
            0L -> "Today"
            1L -> "Yesterday"
            else -> target.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
        }
    }

    fun formatRelativeAgo(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val mins = ChronoUnit.MINUTES.between(Instant.ofEpochMilli(epochMillis), Instant.ofEpochMilli(nowMillis)).coerceAtLeast(0)
        return when {
            mins < 2 -> "Now"
            mins < 60 -> "${mins}m ago"
            mins < 1440 -> "${mins / 60}h ago"
            mins < 2880 -> "Yesterday"
            else -> "${mins / 1440}d ago"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.ENGLISH, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.ENGLISH, "%.1f MB", mb)
            else -> String.format(Locale.ENGLISH, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun greetingForCurrentHour(name: String, hour: Int = LocalTime.now().hour): String {
        val prefix = when (hour) {
            in 0..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
        return if (name.isBlank()) prefix else "$prefix, $name"
    }

    fun formatHourRange(startMillis: Long, endMillis: Long): String {
        val start = epochToLocalTime(startMillis).format(timeFormatter)
        val end = epochToLocalTime(endMillis).format(timeFormatter)
        return "$start – $end"
    }
}
