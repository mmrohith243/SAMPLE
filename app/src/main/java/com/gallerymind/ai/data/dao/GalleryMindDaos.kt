package com.gallerymind.ai.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gallerymind.ai.data.entity.ActivityLogEntity
import com.gallerymind.ai.data.entity.AlbumEntity
import com.gallerymind.ai.data.entity.AlbumMediaCrossRef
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
import com.gallerymind.ai.data.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE isDeleted = 0 ORDER BY dateTaken DESC")
    fun observeAllActive(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isScreenshot = 1 ORDER BY dateTaken DESC")
    fun observeScreenshots(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeDeleted(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isFavourite = 1 ORDER BY dateTaken DESC")
    fun observeFavourites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    fun observeById(id: Long): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE contentUri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 ORDER BY dateTaken DESC")
    suspend fun getAllActive(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isScreenshot = 1 ORDER BY dateTaken DESC")
    suspend fun getScreenshots(): List<MediaItemEntity>

    @Query("SELECT COUNT(*) FROM media_items WHERE isDeleted = 0")
    fun observePhotoCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM media_items WHERE isDeleted = 0 AND isScreenshot = 1")
    fun observeScreenshotCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM media_items WHERE isDeleted = 0")
    fun observeTotalSizeBytes(): Flow<Long>

    @Query("SELECT DISTINCT bucketName FROM media_items WHERE isDeleted = 0")
    suspend fun getBucketNames(): List<String>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND displayName LIKE '%' || :query || '%' ORDER BY dateTaken DESC")
    suspend fun searchByName(query: String): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: MediaItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MediaItemEntity>): List<Long>

    @Update
    suspend fun update(item: MediaItemEntity)

    @Query("UPDATE media_items SET isFavourite = :fav WHERE id = :id")
    suspend fun setFavourite(id: Long, fav: Boolean)

    @Query("UPDATE media_items SET isDeleted = 1, deletedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE media_items SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM media_items WHERE isDemo = 1")
    suspend fun deleteDemoItems()

    @Query("SELECT * FROM media_items WHERE sourceOrigin = 'MEDIASTORE' AND isDeleted = 0")
    suspend fun getMediaStoreItems(): List<MediaItemEntity>

    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums ORDER BY isSystem DESC, name ASC")
    fun observeAlbums(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE id = :id")
    suspend fun getById(id: Long): AlbumEntity?

    @Query("SELECT * FROM albums WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): AlbumEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(album: AlbumEntity): Long

    @Update
    suspend fun update(album: AlbumEntity)

    @Delete
    suspend fun delete(album: AlbumEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMedia(ref: AlbumMediaCrossRef)

    @Query("DELETE FROM album_media_cross_ref WHERE albumId = :albumId AND mediaId = :mediaId")
    suspend fun removeMedia(albumId: Long, mediaId: Long)

    @Query("SELECT m.* FROM media_items m INNER JOIN album_media_cross_ref r ON m.id = r.mediaId WHERE r.albumId = :albumId AND m.isDeleted = 0 ORDER BY m.dateTaken DESC")
    fun observeMediaInAlbum(albumId: Long): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM album_media_cross_ref")
    fun observeAllCrossRefs(): Flow<List<AlbumMediaCrossRef>>
}

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM screenshot_analysis ORDER BY analysedAt DESC")
    fun observeAll(): Flow<List<ScreenshotAnalysisEntity>>

    @Query("SELECT * FROM screenshot_analysis ORDER BY analysedAt DESC")
    suspend fun getAll(): List<ScreenshotAnalysisEntity>

    @Query("SELECT * FROM screenshot_analysis WHERE mediaId = :mediaId LIMIT 1")
    fun observeByMediaId(mediaId: Long): Flow<ScreenshotAnalysisEntity?>

    @Query("SELECT * FROM screenshot_analysis WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getByMediaId(mediaId: Long): ScreenshotAnalysisEntity?

    @Query("SELECT COUNT(*) FROM screenshot_analysis")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM screenshot_analysis WHERE isTaskSuggested = 1 AND suggestionDismissed = 0")
    fun observeActiveSuggestionCount(): Flow<Int>

    @Query("SELECT a.* FROM screenshot_analysis a JOIN screenshot_analysis_fts fts ON a.id = fts.rowid WHERE screenshot_analysis_fts MATCH :ftsQuery")
    suspend fun searchFts(ftsQuery: String): List<ScreenshotAnalysisEntity>

    @Query("SELECT * FROM screenshot_analysis WHERE extractedText LIKE '%' || :query || '%' OR suggestedTitle LIKE '%' || :query || '%' OR detectedCategory LIKE '%' || :query || '%' OR keywords LIKE '%' || :query || '%'")
    suspend fun searchLike(query: String): List<ScreenshotAnalysisEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(analysis: ScreenshotAnalysisEntity): Long

    @Query("UPDATE screenshot_analysis SET extractedText = :text, normalizedText = :normalized WHERE mediaId = :mediaId")
    suspend fun updateText(mediaId: Long, text: String, normalized: String)

    @Query("UPDATE screenshot_analysis SET suggestionDismissed = 1 WHERE mediaId = :mediaId")
    suspend fun dismissSuggestion(mediaId: Long)

    @Query("DELETE FROM screenshot_analysis WHERE mediaId = :mediaId")
    suspend fun deleteByMediaId(mediaId: Long)

    @Query("DELETE FROM screenshot_analysis")
    suspend fun clearAll()

    @Query("UPDATE screenshot_analysis SET extractedText = '', normalizedText = '', highlightedDates = '', highlightedKeywords = ''")
    suspend fun clearExtractedTextOnly()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, COALESCE(dueDateMillis, 9223372036854775807) ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY COALESCE(dueDateMillis, 9223372036854775807) ASC")
    suspend fun getPending(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE isPinned = 1 ORDER BY createdAt DESC")
    fun observePinned(): Flow<List<TaskEntity>>

    @Query("SELECT t.* FROM tasks t JOIN tasks_fts fts ON t.id = fts.rowid WHERE tasks_fts MATCH :ftsQuery")
    suspend fun searchFts(ftsQuery: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%'")
    suspend fun searchLike(query: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAt = :completedAt, updatedAt = :now WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE tasks SET dueDateMillis = :newDueMillis, updatedAt = :now WHERE id = :id")
    suspend fun updateDeadline(id: Long, newDueMillis: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE isCancelled = 0 ORDER BY triggerAtMillis ASC")
    fun observeActive(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE taskId = :taskId AND isCancelled = 0 ORDER BY triggerAtMillis ASC")
    fun observeForTask(taskId: Long): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE taskId = :taskId AND isCancelled = 0")
    suspend fun getActiveForTask(taskId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE isCancelled = 0 AND isTriggered = 0 AND notificationsEnabled = 1")
    suspend fun getPendingToSchedule(): List<ReminderEntity>

    @Query("SELECT COUNT(*) FROM reminders WHERE isCancelled = 0 AND isTriggered = 0 AND notificationsEnabled = 1")
    fun observeActiveCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("UPDATE reminders SET isCancelled = 1 WHERE taskId = :taskId")
    suspend fun cancelForTask(taskId: Long)

    @Query("UPDATE reminders SET isCancelled = 1 WHERE id = :id")
    suspend fun cancelById(id: Long)

    @Query("UPDATE reminders SET isTriggered = 1 WHERE id = :id")
    suspend fun markTriggered(id: Long)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY startMillis ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY startMillis ASC")
    suspend fun getAll(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("SELECT * FROM events WHERE startMillis >= :dayStart AND startMillis < :dayEnd ORDER BY startMillis ASC")
    suspend fun getForDay(dayStart: Long, dayEnd: Long): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM events")
    suspend fun clearAll()

    @Delete
    suspend fun delete(event: EventEntity)
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM smart_groups ORDER BY updatedAt DESC")
    fun observeGroups(): Flow<List<SmartGroupEntity>>

    @Query("SELECT * FROM smart_groups")
    suspend fun getAllGroups(): List<SmartGroupEntity>

    @Query("SELECT * FROM smart_groups WHERE id = :id")
    suspend fun getById(id: Long): SmartGroupEntity?

    @Query("SELECT * FROM group_media_cross_ref")
    fun observeAllCrossRefs(): Flow<List<GroupMediaCrossRef>>

    @Query("SELECT m.* FROM media_items m INNER JOIN group_media_cross_ref r ON m.id = r.mediaId WHERE r.groupId = :groupId AND m.isDeleted = 0 ORDER BY m.dateTaken DESC")
    fun observeMediaForGroup(groupId: Long): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(group: SmartGroupEntity): Long

    @Update
    suspend fun update(group: SmartGroupEntity)

    @Delete
    suspend fun delete(group: SmartGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: GroupMediaCrossRef)

    @Query("DELETE FROM group_media_cross_ref WHERE groupId = :groupId")
    suspend fun clearRefsForGroup(groupId: Long)

    @Query("DELETE FROM smart_groups WHERE isUserRenamed = 0")
    suspend fun clearAutoGroups()

    @Query("DELETE FROM smart_groups")
    suspend fun deleteAll()
}

@Dao
interface FavouriteDao {
    @Query("SELECT * FROM favourites ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavouriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(fav: FavouriteEntity): Long

    @Query("DELETE FROM favourites WHERE itemType = :type AND itemId = :itemId")
    suspend fun remove(type: String, itemId: Long)

    @Query("DELETE FROM favourites WHERE id = :id")
    suspend fun removeById(id: Long)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    @Query("DELETE FROM notifications WHERE type IN (:types)")
    suspend fun deleteByTypes(types: List<String>)
}

@Dao
interface SavedTextDao {
    @Query("SELECT * FROM saved_texts ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedTextEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(text: SavedTextEntity): Long

    @Query("DELETE FROM saved_texts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_texts")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface RevisionDao {
    @Query("SELECT * FROM deadline_revisions ORDER BY detectedAt DESC")
    fun observeAll(): Flow<List<DeadlineRevisionEntity>>

    @Query("SELECT * FROM deadline_revisions WHERE status = 'PENDING' ORDER BY detectedAt DESC")
    fun observePending(): Flow<List<DeadlineRevisionEntity>>

    @Query("SELECT * FROM deadline_revisions WHERE id = :id")
    suspend fun getById(id: Long): DeadlineRevisionEntity?

    @Query("SELECT * FROM deadline_revisions WHERE originalMediaId = :origId AND revisedMediaId = :revId LIMIT 1")
    suspend fun findPair(origId: Long, revId: Long): DeadlineRevisionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(revision: DeadlineRevisionEntity): Long

    @Update
    suspend fun update(revision: DeadlineRevisionEntity)

    @Query("DELETE FROM deadline_revisions")
    suspend fun clearAll()

    @Query("DELETE FROM deadline_revisions WHERE originalMediaId NOT IN (SELECT id FROM media_items) OR revisedMediaId NOT IN (SELECT id FROM media_items)")
    suspend fun deleteOrphaned()
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs WHERE timestamp >= :sinceMillis ORDER BY timestamp DESC")
    fun observeSince(sinceMillis: Long): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}
