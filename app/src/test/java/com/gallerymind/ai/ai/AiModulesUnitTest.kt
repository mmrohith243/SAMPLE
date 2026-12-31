package com.gallerymind.ai.ai

import com.gallerymind.ai.ai.contextguard.ContextGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineUrgency
import com.gallerymind.ai.ai.groupmind.GroupMindEngine
import com.gallerymind.ai.ai.schedulesense.ScheduleSenseEngine
import com.gallerymind.ai.ai.snapaction.SnapActionEngine
import com.gallerymind.ai.data.entity.EventEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class AiModulesUnitTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val refMillis = LocalDateTime.of(2027, 1, 17, 9, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun snapAction_extractsComputerVisionAssignmentAndDeadline() {
        val engine = SnapActionEngine()
        val input = "Submit the Computer Vision assignment on or before 18 January 2027 at 5 PM."
        val res = engine.analyze(input, refMillis, zone)

        assertTrue(res.isActionable)
        assertEquals("Education", res.category)
        assertEquals("High", res.priority)
        assertTrue(res.title.contains("Computer Vision", ignoreCase = true))
        assertTrue(res.hasExplicitTime)
        assertFalse(res.hasAmbiguousDate)
        assertNotNull(res.deadlineMillis)

        val dt = java.time.Instant.ofEpochMilli(res.deadlineMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDate.of(2027, 1, 18), dt.toLocalDate())
        assertEquals(LocalTime.of(17, 0), dt.toLocalTime())
    }

    @Test
    fun snapAction_supportsIndianNumericDateAndFlagsAmbiguity() {
        val engine = SnapActionEngine()
        val nonAmbig = engine.analyze("Submit lab record before 18/01/2027 at 17:00", refMillis, zone)
        assertFalse(nonAmbig.hasAmbiguousDate)
        val dt1 = java.time.Instant.ofEpochMilli(nonAmbig.deadlineMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDate.of(2027, 1, 18), dt1.toLocalDate())
        assertEquals(LocalTime.of(17, 0), dt1.toLocalTime())

        val ambig = engine.analyze("Fee due on 05/04/2027", refMillis, zone)
        assertTrue(ambig.hasAmbiguousDate)
        assertNotNull(ambig.ambiguousDateNote)
    }

    @Test
    fun snapAction_supportsRelativeDatesAndNeverInventsMissingDeadlines() {
        val engine = SnapActionEngine()
        val rel = engine.analyze("Upload project slides tomorrow at 4 PM", refMillis, zone)
        val relDate = java.time.Instant.ofEpochMilli(rel.deadlineMillis!!).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2027, 1, 18), relDate)

        val noDate = engine.analyze("Remember to review the notes carefully.", refMillis, zone)
        assertNull(noDate.deadlineMillis)
        assertFalse(noDate.hasExplicitTime)
    }

    @Test
    fun deadlineGuard_evaluatesUrgencyCorrectly() {
        val engine = DeadlineGuardEngine()
        val overdueTask = TaskEntity(id = 1, title = "OS Lab", dueDateMillis = refMillis - TimeUnit.HOURS.toMillis(5))
        val criticalTask = TaskEntity(id = 2, title = "CV Assignment", dueDateMillis = refMillis + TimeUnit.HOURS.toMillis(10))
        val soonTask = TaskEntity(id = 3, title = "Project Review", dueDateMillis = refMillis + TimeUnit.HOURS.toMillis(40))
        val doneTask = TaskEntity(id = 4, title = "Done Item", dueDateMillis = refMillis - TimeUnit.DAYS.toMillis(2), isCompleted = true)

        assertEquals(DeadlineUrgency.OVERDUE, engine.evaluateTask(overdueTask, refMillis).urgency)
        assertEquals(DeadlineUrgency.CRITICAL, engine.evaluateTask(criticalTask, refMillis).urgency)
        assertEquals(DeadlineUrgency.SOON, engine.evaluateTask(soonTask, refMillis).urgency)
        assertEquals(DeadlineUrgency.COMPLETED, engine.evaluateTask(doneTask, refMillis).urgency)

        val sorted = engine.evaluateAll(listOf(doneTask, soonTask, overdueTask, criticalTask), refMillis)
        assertEquals(listOf(1L, 2L, 3L, 4L), sorted.map { it.task.id })
    }

    @Test
    fun groupMind_clustersRelatedScreenshotsAndDetectsRevisedNotice() {
        val engine = GroupMindEngine()
        val origDue = LocalDateTime.of(2027, 1, 18, 17, 0).atZone(zone).toInstant().toEpochMilli()
        val revDue = LocalDateTime.of(2027, 1, 22, 17, 0).atZone(zone).toInstant().toEpochMilli()

        val orig = ScreenshotAnalysisEntity(
            id = 1,
            mediaId = 10,
            extractedText = "Submit the Computer Vision assignment on or before 18 January 2027 at 5 PM.",
            normalizedText = "Submit the Computer Vision assignment on or before 18 January 2027 at 5 PM.",
            suggestedTitle = "Computer Vision Assignment",
            detectedCategory = "Education",
            detectedDeadlineMillis = origDue,
            analysedAt = 1000L
        )
        val rev = ScreenshotAnalysisEntity(
            id = 2,
            mediaId = 11,
            extractedText = "Updated notice: Computer Vision assignment deadline extended to 22 January 2027 at 5 PM.",
            normalizedText = "Updated notice: Computer Vision assignment deadline extended to 22 January 2027 at 5 PM.",
            suggestedTitle = "Computer Vision Assignment",
            detectedCategory = "Education",
            detectedDeadlineMillis = revDue,
            analysedAt = 2000L
        )
        val unrelated = ScreenshotAnalysisEntity(
            id = 3,
            mediaId = 12,
            extractedText = "Software Testing workshop registration and JUnit QA lab schedule",
            normalizedText = "Software Testing workshop registration and JUnit QA lab schedule",
            suggestedTitle = "Software Testing Workshop",
            detectedCategory = "Events",
            detectedDeadlineMillis = revDue + TimeUnit.DAYS.toMillis(5),
            analysedAt = 3000L
        )

        val clusters = engine.clusterAnalyses(listOf(orig, rev, unrelated))
        assertTrue(clusters.any { it.suggestedName == "Computer Vision" && it.mediaIds.containsAll(listOf(10L, 11L)) })
        assertTrue(clusters.any { it.suggestedName == "Software Testing" && it.mediaIds.contains(12L) })

        val revisions = engine.detectRevisedNotices(listOf(orig, rev, unrelated))
        assertEquals(1, revisions.size)
        assertEquals(10L, revisions.first().originalAnalysis.mediaId)
        assertEquals(11L, revisions.first().revisedAnalysis.mediaId)
    }

    @Test
    fun contextGuard_detectsSensitivePatternsAndRedactsNotifications() {
        val engine = ContextGuardEngine()
        val otpReport = engine.scan("Your OTP verification code is 482913. Do not share.")
        assertTrue(otpReport.hasSensitiveInfo)
        assertTrue("OTP" in otpReport.detectedTypes)

        val panReport = engine.scan("PAN card reference: ABCDE1234F verified")
        assertTrue("PAN ID" in panReport.detectedTypes)

        val safeReport = engine.scan("Submit the Computer Vision assignment on 18 January 2027.")
        assertFalse(safeReport.hasSensitiveInfo)

        val (redactedTitle, redactedBody) = engine.redactForNotification(
            "Bank OTP 482913", "Account debited", isSensitive = true, hideEnabled = true
        )
        assertFalse(redactedTitle.contains("482913"))
        assertTrue(redactedBody.contains("ContextGuard AI"))
    }

    @Test
    fun scheduleSense_detectsExact30MinOverlapAndSuggestsFreeSlot() {
        val engine = ScheduleSenseEngine()
        val today = LocalDate.of(2027, 1, 17)
        val meeting = EventEntity(
            id = 1,
            title = "Project Meeting",
            startMillis = LocalDateTime.of(today, LocalTime.of(10, 0)).atZone(zone).toInstant().toEpochMilli(),
            endMillis = LocalDateTime.of(today, LocalTime.of(11, 0)).atZone(zone).toInstant().toEpochMilli(),
        )
        val seminar = EventEntity(
            id = 2,
            title = "Technical Seminar",
            startMillis = LocalDateTime.of(today, LocalTime.of(10, 30)).atZone(zone).toInstant().toEpochMilli(),
            endMillis = LocalDateTime.of(today, LocalTime.of(11, 30)).atZone(zone).toInstant().toEpochMilli(),
        )

        val conflicts = engine.detectConflicts(listOf(meeting, seminar), emptyList(), zone)
        assertEquals(1, conflicts.size)
        val c = conflicts.first()
        assertEquals(30L, c.overlapMinutes)
        assertNotNull(c.suggestedStartMillis)
        val suggestedStart = java.time.Instant.ofEpochMilli(c.suggestedStartMillis!!).atZone(zone).toLocalTime()
        assertEquals(LocalTime.of(11, 30), suggestedStart)
    }

    @Test
    fun scheduleSense_reschedulesSecondEventWhenFirstIsTask() {
        val engine = ScheduleSenseEngine()
        val today = LocalDate.of(2027, 1, 17)
        val task = TaskEntity(
            id = 10,
            title = "Submit Quiz",
            dueDateMillis = LocalDateTime.of(today, LocalTime.of(10, 0)).atZone(zone).toInstant().toEpochMilli(),
            hasTime = true
        )
        val event = EventEntity(
            id = 20,
            title = "Team Sync",
            startMillis = LocalDateTime.of(today, LocalTime.of(10, 15)).atZone(zone).toInstant().toEpochMilli(),
            endMillis = LocalDateTime.of(today, LocalTime.of(11, 0)).atZone(zone).toInstant().toEpochMilli()
        )

        val conflicts = engine.detectConflicts(listOf(event), listOf(task), zone)
        assertEquals(1, conflicts.size)
        val movable = engine.reschedulableEvent(conflicts.first())
        assertNotNull(movable)
        assertEquals(20L, movable?.id)
        assertTrue(engine.formatSuggestionMessage(conflicts.first()).contains("Team Sync"))
    }
}
