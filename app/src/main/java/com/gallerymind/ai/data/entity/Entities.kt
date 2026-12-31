package com.gallerymind.ai.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/** 1. UserProfileEntity */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val role: String = "Student", // Student | Professional
    val avatarUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/** 2. MediaItemEntity - stores content URIs only, never duplicates original photos */
@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["contentUri"], unique = true),
        Index(value = ["isScreenshot"]),
        Index(value = ["dateTaken"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contentUri: String,
    val displayName: String,
    val mimeType: String = "image/jpeg",
    val bucketName: String = "Camera",
    val relativePath: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0,
    val dateTaken: Long = System.currentTimeMillis(),
    val isScreenshot: Boolean = false,
    val isFavourite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val isDemo: Boolean = false,
    val sourceOrigin: String = "MEDIASTORE" // MEDIASTORE | PICKER | CAMERA | DEMO
)

/** 3. AlbumEntity - virtual albums (no file duplication) */
@Entity(
    tableName = "albums",
    indices = [Index(value = ["name"], unique = true)]
)
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isSystem: Boolean = false,
    val coverMediaUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** 4. AlbumMediaCrossRef */
@Entity(
    tableName = "album_media_cross_ref",
    primaryKeys = ["albumId", "mediaId"],
    foreignKeys = [
        ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = MediaItemEntity::class, parentColumns = ["id"], childColumns = ["mediaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("albumId"), Index("mediaId")]
)
data class AlbumMediaCrossRef(
    val albumId: Long,
    val mediaId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

/** 5. ScreenshotAnalysisEntity */
@Entity(
    tableName = "screenshot_analysis",
    foreignKeys = [
        ForeignKey(entity = MediaItemEntity::class, parentColumns = ["id"], childColumns = ["mediaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["mediaId"], unique = true)]
)
data class ScreenshotAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long,
    val extractedText: String,
    val normalizedText: String,
    val imageLabels: String = "", // comma-separated ML Kit image labels
    val detectedCategory: String = "Documents",
    val suggestedTitle: String = "",
    val suggestedDescription: String = "",
    val suggestedPriority: String = "Medium",
    val detectedDeadlineMillis: Long? = null,
    val hasExplicitTime: Boolean = false,
    val hasAmbiguousDate: Boolean = false,
    val ambiguousDateNote: String? = null,
    val highlightedDates: String = "", // pipe-separated
    val highlightedKeywords: String = "", // pipe-separated
    val hasSensitiveInfo: Boolean = false,
    val sensitiveTypes: String = "", // comma-separated e.g. OTP,PAN,CARD
    val isTaskSuggested: Boolean = false,
    val suggestionDismissed: Boolean = false,
    val keywords: String = "", // comma-separated TF-IDF terms
    val analysedAt: Long = System.currentTimeMillis()
)

/** FTS4 index for fast offline Smart Search over OCR text */
@Fts4(contentEntity = ScreenshotAnalysisEntity::class)
@Entity(tableName = "screenshot_analysis_fts")
data class AnalysisFtsEntity(
    val extractedText: String,
    val suggestedTitle: String,
    val detectedCategory: String,
    val keywords: String
)

/** 6. TaskEntity */
@Entity(
    tableName = "tasks",
    indices = [
        Index("dueDateMillis"),
        Index("isCompleted"),
        Index("category"),
        Index("sourceMediaId")
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Education",
    val priority: String = "Medium", // Low | Medium | High
    val dueDateMillis: Long? = null,
    val hasTime: Boolean = true,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isPinned: Boolean = false,
    val reminderLabel: String = "None",
    val notes: String = "",
    val sourceMediaId: Long? = null,
    val sourceMediaUri: String? = null,
    val groupId: Long? = null,
    val isSensitive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** FTS4 index for fast offline Smart Search over tasks */
@Fts4(contentEntity = TaskEntity::class)
@Entity(tableName = "tasks_fts")
data class TaskFtsEntity(
    val title: String,
    val description: String,
    val category: String,
    val notes: String
)

/** 7. ReminderEntity */
@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("taskId"), Index("triggerAtMillis")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val offsetLabel: String = "1 day before",
    val triggerAtMillis: Long,
    val repeatRule: String = "Once", // Once | Daily | Weekly
    val notificationsEnabled: Boolean = true,
    val isTriggered: Boolean = false,
    val isCancelled: Boolean = false,
    val requestCode: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/** 8. EventEntity */
@Entity(
    tableName = "events",
    indices = [Index("startMillis"), Index("endMillis")]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Meetings",
    val startMillis: Long,
    val endMillis: Long,
    val location: String = "",
    val relatedTaskId: Long? = null,
    val sourceMediaId: Long? = null,
    val colorHex: Long = 0xFF2563EB,
    val createdAt: Long = System.currentTimeMillis()
)

/** 9. SmartGroupEntity */
@Entity(tableName = "smart_groups")
data class SmartGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keywords: String = "",
    val coverUri: String? = null,
    val taskCount: Int = 0,
    val isUserRenamed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

/** 10. GroupMediaCrossRef */
@Entity(
    tableName = "group_media_cross_ref",
    primaryKeys = ["groupId", "mediaId"],
    foreignKeys = [
        ForeignKey(entity = SmartGroupEntity::class, parentColumns = ["id"], childColumns = ["groupId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = MediaItemEntity::class, parentColumns = ["id"], childColumns = ["mediaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("groupId"), Index("mediaId")]
)
data class GroupMediaCrossRef(
    val groupId: Long,
    val mediaId: Long,
    val similarityScore: Float = 0f
)

/** 11. FavouriteEntity */
@Entity(
    tableName = "favourites",
    indices = [Index(value = ["itemType", "itemId"], unique = true)]
)
data class FavouriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String, // PHOTO | SCREENSHOT | DOCUMENT | TASK | TEXT
    val itemId: Long,
    val title: String,
    val subtitle: String = "",
    val mediaUri: String? = null,
    val savedAt: Long = System.currentTimeMillis()
)

/** 12. NotificationEntity */
@Entity(
    tableName = "notifications",
    indices = [Index("createdAt"), Index("isRead")]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // DEADLINE | SUGGESTION | CONFLICT | REVISED | REMINDER | COMPLETED
    val title: String,
    val subtitle: String,
    val targetRoute: String = "tasks",
    val targetId: Long? = null,
    val isRead: Boolean = false,
    val isRedacted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** 13. SavedTextEntity */
@Entity(
    tableName = "saved_texts",
    indices = [Index("mediaId")]
)
data class SavedTextEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long? = null,
    val mediaUri: String? = null,
    val title: String,
    val content: String,
    val isSensitive: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

/** 14. SearchHistoryEntity */
@Entity(
    tableName = "search_history",
    indices = [Index(value = ["query"], unique = true)]
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

/** 15. DeadlineRevisionEntity */
@Entity(
    tableName = "deadline_revisions",
    indices = [Index("status"), Index("relatedTaskId")]
)
data class DeadlineRevisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val relatedTaskId: Long? = null,
    val title: String,
    val originalMediaId: Long,
    val originalMediaUri: String,
    val originalText: String,
    val originalDeadlineMillis: Long,
    val revisedMediaId: Long,
    val revisedMediaUri: String,
    val revisedText: String,
    val revisedDeadlineMillis: Long,
    val similarityScore: Float = 0f,
    val status: String = "PENDING", // PENDING | UPDATED | KEPT_ORIGINAL | SEPARATED | DISMISSED
    val detectedAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/** 16. ActivityLogEntity */
@Entity(
    tableName = "activity_logs",
    indices = [Index("timestamp")]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String, // SCAN | TASK_CREATED | TASK_COMPLETED | REMINDER_SET | REVISION_RESOLVED
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
