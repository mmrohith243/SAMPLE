package com.gallerymind.ai.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.gallerymind.ai.data.dao.ActivityLogDao
import com.gallerymind.ai.data.dao.AlbumDao
import com.gallerymind.ai.data.dao.AnalysisDao
import com.gallerymind.ai.data.dao.EventDao
import com.gallerymind.ai.data.dao.FavouriteDao
import com.gallerymind.ai.data.dao.GroupDao
import com.gallerymind.ai.data.dao.MediaDao
import com.gallerymind.ai.data.dao.NotificationDao
import com.gallerymind.ai.data.dao.ReminderDao
import com.gallerymind.ai.data.dao.RevisionDao
import com.gallerymind.ai.data.dao.SavedTextDao
import com.gallerymind.ai.data.dao.SearchHistoryDao
import com.gallerymind.ai.data.dao.TaskDao
import com.gallerymind.ai.data.dao.UserProfileDao
import com.gallerymind.ai.data.entity.ActivityLogEntity
import com.gallerymind.ai.data.entity.AlbumEntity
import com.gallerymind.ai.data.entity.AlbumMediaCrossRef
import com.gallerymind.ai.data.entity.AnalysisFtsEntity
import com.gallerymind.ai.data.entity.DeadlineRevisionEntity
import com.gallerymind.ai.data.entity.EventEntity
import com.gallerymind.ai.data.entity.FavouriteEntity
import com.gallerymind.ai.data.entity.GroupMediaCrossRef
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.NotificationEntity
import com.gallerymind.ai.data.entity.ReminderEntity
import com.gallerymind.ai.data.entity.SavedTextEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.data.entity.SearchHistoryEntity
import com.gallerymind.ai.data.entity.SmartGroupEntity
import com.gallerymind.ai.data.entity.TaskEntity
import com.gallerymind.ai.data.entity.TaskFtsEntity
import com.gallerymind.ai.data.entity.UserProfileEntity

@Database(
    entities = [
        UserProfileEntity::class,
        MediaItemEntity::class,
        AlbumEntity::class,
        AlbumMediaCrossRef::class,
        ScreenshotAnalysisEntity::class,
        AnalysisFtsEntity::class,
        TaskEntity::class,
        TaskFtsEntity::class,
        ReminderEntity::class,
        EventEntity::class,
        SmartGroupEntity::class,
        GroupMediaCrossRef::class,
        FavouriteEntity::class,
        NotificationEntity::class,
        SavedTextEntity::class,
        SearchHistoryEntity::class,
        DeadlineRevisionEntity::class,
        ActivityLogEntity::class,
    ],
    version = 1,
    exportSchema = true
)
abstract class GalleryMindDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun mediaDao(): MediaDao
    abstract fun albumDao(): AlbumDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun taskDao(): TaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun eventDao(): EventDao
    abstract fun groupDao(): GroupDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun notificationDao(): NotificationDao
    abstract fun savedTextDao(): SavedTextDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun revisionDao(): RevisionDao
    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        const val DATABASE_NAME = "gallerymind_ai.db"
    }
}
