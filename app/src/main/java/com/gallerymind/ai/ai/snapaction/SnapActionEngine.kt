package com.gallerymind.ai.ai.snapaction

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class SnapActionResult(
    val normalizedText: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val deadlineMillis: Long?,
    val hasExplicitTime: Boolean,
    val hasAmbiguousDate: Boolean,
    val ambiguousDateNote: String?,
    val suggestedReminderLabel: String,
    val highlightedDates: List<String>,
    val highlightedKeywords: List<String>,
    val isActionable: Boolean,
)

/**
 * Deterministic NLP pipeline for SnapAction AI:
 * converts raw OCR text into editable task suggestions without inventing missing deadlines or times.
 */
@Singleton
class SnapActionEngine @Inject constructor() {

    private val actionKeywords = listOf(
        "submit", "submission", "assignment", "deadline", "due", "upload", "register",
        "registration", "exam", "examination", "timetable", "schedule", "meeting",
        "seminar", "review", "presentation", "lab", "record", "viva", "project",
        "complete", "prepare", "attend", "quiz", "test", "workshop", "fee", "payment",
        "pay", "renew", "reminder", "appointment", "interview", "report", "portal"
    )

    private val highPriorityKeywords = listOf(
        "urgent", "asap", "immediately", "final", "mandatory", "on or before", "last date",
        "assignment", "exam", "examination", "deadline", "viva", "submission", "overdue", "due"
    )

    private val lowPriorityKeywords = listOf(
        "optional", "fyi", "reminder", "casual", "note", "info", "announcement"
    )

    private val monthMap: Map<String, Month> = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER,
    )

    private val dayOfWeekMap: Map<String, DayOfWeek> = mapOf(
        "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY,
    )

    fun analyze(
        rawText: String,
        sourceTimestampMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): SnapActionResult {
        val normalized = normalizeText(rawText)
        if (normalized.isBlank()) {
            return SnapActionResult(
                normalizedText = "",
                title = "",
                description = "",
                category = "Documents",
                priority = "Low",
                deadlineMillis = null,
                hasExplicitTime = false,
                hasAmbiguousDate = false,
                ambiguousDateNote = null,
                suggestedReminderLabel = "1 day before",
                highlightedDates = emptyList(),
                highlightedKeywords = emptyList(),
                isActionable = false,
            )
        }

        val referenceDate = Instant.ofEpochMilli(sourceTimestampMillis).atZone(zoneId).toLocalDate()
        val lower = normalized.lowercase(Locale.ENGLISH)
        val matchedKeywords = actionKeywords.filter { kw ->
            Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower)
        }
        val dateMatch = extractDate(normalized, referenceDate)
        val timeMatch = extractTime(normalized)

        val deadlineMillis = dateMatch.date?.let { date ->
            val time = timeMatch.time ?: LocalTime.of(9, 0)
            LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
        }

        val category = classifyCategory(lower)
        val priority = classifyPriority(lower, deadlineMillis, sourceTimestampMillis, matchedKeywords.isNotEmpty())
        val title = extractTitle(normalized, category)
        val description = extractActionSentence(normalized)
        val suggestedReminder = suggestReminder(deadlineMillis, timeMatch.time != null, sourceTimestampMillis)

        val highlightsDates = buildList {
            dateMatch.matchedText?.let { add(it) }
            timeMatch.matchedText?.let { add(it) }
        }

        val isActionable = matchedKeywords.isNotEmpty() || dateMatch.date != null

        return SnapActionResult(
            normalizedText = normalized,
            title = title,
            description = description,
            category = category,
            priority = priority,
            deadlineMillis = deadlineMillis,
            hasExplicitTime = timeMatch.time != null,
            hasAmbiguousDate = dateMatch.isAmbiguous,
            ambiguousDateNote = dateMatch.ambiguityNote,
            suggestedReminderLabel = suggestedReminder,
            highlightedDates = highlightsDates,
            highlightedKeywords = matchedKeywords.distinct().take(8),
            isActionable = isActionable
        )
    }

    fun normalizeText(raw: String): String =
        raw.replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .lines()
            .joinToString("\n") { it.trim() }
            .trim()

    private data class DateMatch(
        val date: LocalDate?,
        val matchedText: String?,
        val isAmbiguous: Boolean = false,
        val ambiguityNote: String? = null,
    )

    private data class TimeMatch(
        val time: LocalTime?,
        val matchedText: String?,
    )

    private fun extractDate(text: String, refDate: LocalDate): DateMatch {
        // 1. "18 January 2027" or "18th Jan, 2027" or "18 Jan"
        val dmyTextRegex = Regex(
            """\b(\d{1,2})(?:st|nd|rd|th)?\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?:\s*,?\s*(\d{4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        dmyTextRegex.find(text)?.let { m ->
            val day = m.groupValues[1].toIntOrNull()
            val month = monthMap[m.groupValues[2].lowercase(Locale.ENGLISH)]
            val year = m.groupValues[3].toIntOrNull() ?: inferYear(month, day, refDate)
            if (day != null && month != null) {
                val safeDate = runCatching { LocalDate.of(year, month, day) }.getOrNull()
                if (safeDate != null) {
                    return DateMatch(safeDate, m.value)
                }
            }
        }

        // 2. "Jan 18" or "January 18, 2027"
        val mdyTextRegex = Regex(
            """\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?(?:\s*,?\s*(\d{4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        mdyTextRegex.find(text)?.let { m ->
            val month = monthMap[m.groupValues[1].lowercase(Locale.ENGLISH)]
            val day = m.groupValues[2].toIntOrNull()
            val year = m.groupValues[3].toIntOrNull() ?: inferYear(month, day, refDate)
            if (day != null && month != null) {
                val safeDate = runCatching { LocalDate.of(year, month, day) }.getOrNull()
                if (safeDate != null) {
                    return DateMatch(safeDate, m.value)
                }
            }
        }

        // 3. Indian numeric format: "18/01/2027" or "18-01-2027"
        val numericRegex = Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](\d{2,4})\b""")
        numericRegex.find(text)?.let { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@let
            val second = m.groupValues[2].toIntOrNull() ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull() ?: return@let
            val year = if (rawYear < 100) 2000 + rawYear else rawYear
            if (first in 1..31 && second in 1..12) {
                val date = runCatching { LocalDate.of(year, second, first) }.getOrNull()
                val ambiguous = first in 1..12 && second in 1..12 && first != second
                if (date != null) {
                    return DateMatch(
                        date = date,
                        matchedText = m.value,
                        isAmbiguous = ambiguous,
                        ambiguityNote = if (ambiguous) {
                            "Interpreted ${m.value} using Indian format (DD/MM/YYYY). Please confirm."
                        } else null
                    )
                }
            } else if (second in 1..31 && first in 1..12) {
                val date = runCatching { LocalDate.of(year, first, second) }.getOrNull()
                if (date != null) {
                    return DateMatch(
                        date = date,
                        matchedText = m.value,
                        isAmbiguous = true,
                        ambiguityNote = "Interpreted ${m.value} as MM/DD/YYYY. Please confirm."
                    )
                }
            }
        }

        // 4. Relative keywords resolved against source timestamp
        val lower = text.lowercase(Locale.ENGLISH)
        if (Regex("\\btomorrow\\b").containsMatchIn(lower)) {
            return DateMatch(refDate.plusDays(1), "Tomorrow")
        }
        if (Regex("\\btoday\\b").containsMatchIn(lower)) {
            return DateMatch(refDate, "Today")
        }
        val nextDayRegex = Regex("""\bnext\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday|mon|tue|wed|thu|fri|sat|sun)\b""", RegexOption.IGNORE_CASE)
        nextDayRegex.find(lower)?.let { m ->
            val targetDow = dayOfWeekMap[m.groupValues[1].lowercase(Locale.ENGLISH)]
            if (targetDow != null) {
                return DateMatch(refDate.with(TemporalAdjusters.next(targetDow)), m.value)
            }
        }

        // No date present — NEVER invent one
        return DateMatch(null, null)
    }

    private fun inferYear(month: Month?, day: Int?, refDate: LocalDate): Int {
        if (month == null || day == null) return refDate.year
        val candidate = runCatching { LocalDate.of(refDate.year, month, day) }.getOrNull() ?: return refDate.year
        return if (candidate.isBefore(refDate.minusDays(7))) refDate.year + 1 else refDate.year
    }

    private fun extractTime(text: String): TimeMatch {
        // Check explicit "noon" / "midnight"
        val lower = text.lowercase(Locale.ENGLISH)
        Regex("""\bnoon\b""").find(lower)?.let { return TimeMatch(LocalTime.NOON, it.value) }
        Regex("""\bmidnight\b""").find(lower)?.let { return TimeMatch(LocalTime.MIDNIGHT, it.value) }

        // "5 PM", "5:30 pm", "11:15 A.M."
        val amPmRegex = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)\b""", RegexOption.IGNORE_CASE)
        amPmRegex.find(text)?.let { m ->
            val hourRaw = m.groupValues[1].toIntOrNull() ?: return@let
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val isPm = m.groupValues[3].lowercase(Locale.ENGLISH).startsWith("p")
            if (hourRaw in 1..12 && minute in 0..59) {
                val hour24 = when {
                    isPm && hourRaw < 12 -> hourRaw + 12
                    !isPm && hourRaw == 12 -> 0
                    else -> hourRaw
                }
                return TimeMatch(LocalTime.of(hour24, minute), m.value)
            }
        }

        // 24-hour "17:00" (avoid matching ratios or dates)
        val h24Regex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
        h24Regex.find(text)?.let { m ->
            val h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toInt()
            return TimeMatch(LocalTime.of(h, min), m.value)
        }

        // No explicit time — NEVER invent one
        return TimeMatch(null, null)
    }

    private fun classifyCategory(lower: String): String = when {
        listOf("assignment", "exam", "examination", "timetable", "lab", "record", "lecture", "syllabus", "quiz", "course", "subject", "college", "university", "semester").any { it in lower } -> "Education"
        listOf("project", "review", "sprint", "deploy", "presentation", "demo", "repo", "prototype").any { it in lower } -> "Project"
        listOf("meeting", "call", "sync", "standup", "interview", "zoom", "teams").any { it in lower } -> "Meetings"
        listOf("seminar", "workshop", "event", "register", "registration", "hackathon", "webinar", "conference", "fest").any { it in lower } -> "Events"
        listOf("invoice", "bill", "payment", "receipt", "fee", "upi", "bank", "transaction", "salary").any { it in lower } -> "Finance"
        listOf("passport", "aadhaar", "pan", "id card", "certificate", "form", "notice", "pdf").any { it in lower } -> "Documents"
        else -> "Personal"
    }

    private fun classifyPriority(
        lower: String,
        deadlineMillis: Long?,
        nowMillis: Long,
        hasActionKeyword: Boolean
    ): String {
        val hoursAway = deadlineMillis?.let { (it - nowMillis) / (1000L * 60 * 60) }
        return when {
            hoursAway != null && hoursAway in -24..48 -> "High"
            highPriorityKeywords.any { it in lower } -> "High"
            lowPriorityKeywords.any { it in lower } && !hasActionKeyword -> "Low"
            hasActionKeyword || deadlineMillis != null -> "Medium"
            else -> "Low"
        }
    }

    private fun extractTitle(normalized: String, category: String): String {
        // Specific assignment/subject pattern: e.g. "Submit the Computer Vision assignment ..."
        val submitRegex = Regex(
            """(?:submit|complete|upload|prepare|attend|register for)\s+(?:the\s+)?([A-Za-z0-9 &:\-/]{3,48}?)(?:\s+(?:on|by|before|due|at|to|in|\d)|\n|$)""",
            RegexOption.IGNORE_CASE
        )
        submitRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()?.let { raw ->
            if (raw.length >= 4) {
                return raw.split(" ")
                    .joinToString(" ") { word ->
                        if (word.length <= 2 && word.uppercase(Locale.ENGLISH) == word) word
                        else word.replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                    }
                    .take(56)
            }
        }

        // Fallback to first meaningful line
        val lines = normalized.lines().map { it.trim() }.filter { it.length >= 4 }
        val candidate = lines.firstOrNull { line ->
            val l = line.lowercase(Locale.ENGLISH)
            !l.startsWith("http") && !l.startsWith("note:") && line.count { it.isLetter() } >= 3
        } ?: "$category Item"
        return candidate
            .replace(Regex("""\s+on or before.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+before.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(56)
    }

    private fun extractActionSentence(normalized: String): String {
        val sentences = normalized.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val best = sentences.firstOrNull { s ->
            val l = s.lowercase(Locale.ENGLISH)
            actionKeywords.any { it in l }
        } ?: sentences.firstOrNull().orEmpty()
        return best.take(160)
    }

    private fun suggestReminder(deadlineMillis: Long?, hasExplicitTime: Boolean, nowMillis: Long): String {
        if (deadlineMillis == null) return "None"
        val hoursUntil = (deadlineMillis - nowMillis) / (1000.0 * 60 * 60)
        return when {
            hoursUntil <= 2 -> "10 minutes before"
            hoursUntil <= 18 -> "1 hour before"
            hoursUntil >= 120 && !hasExplicitTime -> "3 days before"
            else -> "1 day before"
        }
    }
}
