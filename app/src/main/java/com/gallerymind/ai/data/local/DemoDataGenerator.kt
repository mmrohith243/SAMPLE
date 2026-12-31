package com.gallerymind.ai.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.gallerymind.ai.R
import com.gallerymind.ai.data.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Explicitly-labelled optional Demo Mode generator.
 * NEVER invoked automatically in normal app operation.
 * Renders real text-bearing PNG notice screenshots so ML Kit OCR actually processes them.
 */
@Singleton
class DemoDataGenerator @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    data class GeneratedDemoMedia(
        val items: List<MediaItemEntity>,
    )

    suspend fun generateSampleMedia(): GeneratedDemoMedia = withContext(Dispatchers.IO) {
        val demoDir = File(context.filesDir, "demo_media").apply { mkdirs() }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val items = mutableListOf<MediaItemEntity>()

        fun makeUri(file: File): String =
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()

        // Copy bundled Figma sample photos (for clearly labelled Demo Mode only)
        val photoSpecs = listOf(
            Triple(R.drawable.onboard_lake, "demo_alpine_lake.jpg", "Camera"),
            Triple(R.drawable.sample_jaipur, "demo_jaipur_hawa_mahal.jpg", "Camera"),
            Triple(R.drawable.onboard_blossoms, "demo_pink_blossoms.jpg", "Camera"),
            Triple(R.drawable.onboard_sunset, "demo_sunset_surf.jpg", "Camera"),
            Triple(R.drawable.sample_campus, "demo_college_campus.jpg", "College Notes"),
            Triple(R.drawable.sample_notebook, "demo_study_notes.jpg", "College Notes"),
            Triple(R.drawable.sample_code, "demo_code_laptop.jpg", "Documents"),
            Triple(R.drawable.sample_coffee, "demo_coffee_break.jpg", "Downloads"),
            Triple(R.drawable.sample_forest, "demo_forest_trail.jpg", "Camera"),
            Triple(R.drawable.sample_cat, "demo_tabby_cat.jpg", "Camera"),
        )
        photoSpecs.forEachIndexed { idx, (resId, fileName, bucket) ->
            val target = File(demoDir, fileName)
            if (!target.exists()) {
                context.resources.openRawResource(resId).use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
            }
            val taken = today.minusDays((idx / 3).toLong()).atTime(10 + idx % 8, 15).atZone(zone).toInstant().toEpochMilli()
            items.add(
                MediaItemEntity(
                    contentUri = makeUri(target),
                    displayName = fileName,
                    mimeType = "image/jpeg",
                    bucketName = bucket,
                    relativePath = "Pictures/$bucket/",
                    width = 1080,
                    height = 1080,
                    sizeBytes = target.length(),
                    dateTaken = taken,
                    isScreenshot = false,
                    isFavourite = idx in listOf(0, 1, 9),
                    isDemo = true,
                    sourceOrigin = "DEMO"
                )
            )
        }

        // Render REAL high-contrast PNG screenshots so ML Kit OCR reads genuine text from pixels!
        val dayAfter = today.plusDays(1)
        val dayPlus5 = today.plusDays(5)
        val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy")

        val screenshotSpecs = listOf(
            NoticeSpec(
                fileName = "Screenshot_CV_Assignment_Original.png",
                header = "CS • Computer Vision",
                title = "Computer Vision Assignment",
                bodyLines = listOf(
                    "Submit the Computer Vision assignment",
                    "on or before ${dayAfter.format(fmt)} at 5:00 PM.",
                    "Upload the edge detection examples",
                    "and report to the class portal."
                ),
                accentHex = "#2563EB",
                bgHex = "#EDF3FF",
                daysAgo = 1
            ),
            NoticeSpec(
                fileName = "Screenshot_CV_Assignment_Revised.png",
                header = "CS • Revised Notice",
                title = "Revised: Computer Vision Assignment",
                bodyLines = listOf(
                    "UPDATED NOTICE: The Computer Vision",
                    "assignment submission deadline is extended",
                    "to ${dayPlus5.format(fmt)} at 5:00 PM.",
                    "Submit on the class portal."
                ),
                accentHex = "#08775A",
                bgHex = "#E4F7F0",
                daysAgo = 0
            ),
            NoticeSpec(
                fileName = "Screenshot_Project_Review.png",
                header = "Project Team",
                title = "Capstone Project Review",
                bodyLines = listOf(
                    "Prepare review slides and working demo.",
                    "Project review scheduled on",
                    "${today.plusDays(3).format(fmt)} at 2:00 PM",
                    "in Seminar Hall B."
                ),
                accentHex = "#994C05",
                bgHex = "#FFF3DC",
                daysAgo = 0
            ),
            NoticeSpec(
                fileName = "Screenshot_Exam_Timetable.png",
                header = "Exam Office",
                title = "Examination Timetable Notice",
                bodyLines = listOf(
                    "Software Testing final examination",
                    "and Operating Systems lab record",
                    "submission due ${today.plusDays(7).format(fmt)} at 9:00 AM.",
                    "Carry your college ID card."
                ),
                accentHex = "#7C3AED",
                bgHex = "#F3EDFF",
                daysAgo = 2
            ),
            NoticeSpec(
                fileName = "Screenshot_Bank_OTP_Sample.png",
                header = "Secure Alert",
                title = "Verification Message",
                bodyLines = listOf(
                    "Your OTP verification code is 482913.",
                    "Do not share this one-time password.",
                    "Account no ending 4421 debited Rs 500",
                    "UPI ref: student@okaxis"
                ),
                accentHex = "#B42332",
                bgHex = "#FFECEE",
                daysAgo = 3
            ),
        )

        screenshotSpecs.forEachIndexed { idx, spec ->
            val file = File(demoDir, spec.fileName)
            renderNoticePng(file, spec)
            val taken = today.minusDays(spec.daysAgo.toLong())
                .atTime(LocalTime.of(9 + idx, 36))
                .atZone(zone).toInstant().toEpochMilli()
            items.add(
                MediaItemEntity(
                    contentUri = makeUri(file),
                    displayName = spec.fileName,
                    mimeType = "image/png",
                    bucketName = "Screenshots",
                    relativePath = "Pictures/Screenshots/",
                    width = 1080,
                    height = 1440,
                    sizeBytes = file.length(),
                    dateTaken = taken,
                    isScreenshot = true,
                    isFavourite = idx == 0,
                    isDemo = true,
                    sourceOrigin = "DEMO"
                )
            )
        }

        GeneratedDemoMedia(items)
    }

    private data class NoticeSpec(
        val fileName: String,
        val header: String,
        val title: String,
        val bodyLines: List<String>,
        val accentHex: String,
        val bgHex: String,
        val daysAgo: Int,
    )

    private fun renderNoticePng(file: File, spec: NoticeSpec) {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#F8FAFC"))

        val cardRect = RectF(64f, 120f, width - 64f, height - 120f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.bgHex)
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val headerRect = RectF(64f, 120f, width - 64f, 290f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.accentHex)
        }
        canvas.drawRoundRect(headerRect, 48f, 48f, headerPaint)

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(spec.header, 120f, 224f, headerTextPaint)

        val maxTextWidth = width - 240f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        // Auto-shrink title so long text never clips off the right edge during ML Kit OCR
        while (titlePaint.measureText(spec.title) > maxTextWidth && titlePaint.textSize > 32f) {
            titlePaint.textSize -= 2f
        }
        canvas.drawText(spec.title, 120f, 420f, titlePaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        var y = 550f
        spec.bodyLines.forEach { rawLine ->
            val words = rawLine.split(" ")
            var current = ""
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (bodyPaint.measureText(candidate) <= maxTextWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) {
                        canvas.drawText(current, 120f, y, bodyPaint)
                        y += 66f
                    }
                    current = word
                }
            }
            if (current.isNotEmpty()) {
                canvas.drawText(current, 120f, y, bodyPaint)
                y += 70f
            }
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.accentHex)
            alpha = 40
        }
        canvas.drawRoundRect(RectF(120f, y + 60f, width - 120f, y + 180f), 28f, 28f, badgePaint)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.accentHex)
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("GalleryMind AI • Sample Notice", 160f, y + 132f, footerPaint)

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
    }
}
