package com.gallerymind.ai.di

import android.content.Context
import androidx.room.Room
import com.gallerymind.ai.ai.ocr.MlKitOcrEngine
import com.gallerymind.ai.ai.ocr.OcrEngine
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
import com.gallerymind.ai.data.database.GalleryMindDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GalleryMindDatabase =
        Room.databaseBuilder(
            context,
            GalleryMindDatabase::class.java,
            GalleryMindDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideUserProfileDao(db: GalleryMindDatabase): UserProfileDao = db.userProfileDao()
    @Provides fun provideMediaDao(db: GalleryMindDatabase): MediaDao = db.mediaDao()
    @Provides fun provideAlbumDao(db: GalleryMindDatabase): AlbumDao = db.albumDao()
    @Provides fun provideAnalysisDao(db: GalleryMindDatabase): AnalysisDao = db.analysisDao()
    @Provides fun provideTaskDao(db: GalleryMindDatabase): TaskDao = db.taskDao()
    @Provides fun provideReminderDao(db: GalleryMindDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideEventDao(db: GalleryMindDatabase): EventDao = db.eventDao()
    @Provides fun provideGroupDao(db: GalleryMindDatabase): GroupDao = db.groupDao()
    @Provides fun provideFavouriteDao(db: GalleryMindDatabase): FavouriteDao = db.favouriteDao()
    @Provides fun provideNotificationDao(db: GalleryMindDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideSavedTextDao(db: GalleryMindDatabase): SavedTextDao = db.savedTextDao()
    @Provides fun provideSearchHistoryDao(db: GalleryMindDatabase): SearchHistoryDao = db.searchHistoryDao()
    @Provides fun provideRevisionDao(db: GalleryMindDatabase): RevisionDao = db.revisionDao()
    @Provides fun provideActivityLogDao(db: GalleryMindDatabase): ActivityLogDao = db.activityLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class OcrModule {
    @Binds
    @Singleton
    abstract fun bindOcrEngine(impl: MlKitOcrEngine): OcrEngine
}
