package com.gallerymind.ai.data.repository

import android.content.Context
import android.net.Uri
import com.gallerymind.ai.ai.contextguard.ContextGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineGuardEngine
import com.gallerymind.ai.ai.groupmind.GroupMindEngine
import com.gallerymind.ai.ai.ocr.OcrEngine
import com.gallerymind.ai.ai.schedulesense.ScheduleConflict
import com.gallerymind.ai.ai.schedulesense.ScheduleSenseEngine
import com.gallerymind.ai.ai.snapaction.SnapActionEngine
import com.gallerymind.ai.core.network.BackendApiClient
import com.gallerymind.ai.core.network.BackendHealth
import com.gallerymind.ai.core.notifications.NotificationHelper
import com.gallerymind.ai.core.notifications.ReminderScheduler
import com.gallerymind.ai.core.permissions.MediaAccessLevel
import com.gallerymind.ai.core.permissions.PermissionHelper
import com.gallerymind.ai.core.utils.DateTimeUtils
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
import com.gallerymind.ai.data.local.DemoDataGenerator
import com.gallerymind.ai.data.local.MediaStoreScanner
import com.gallerymind.ai.data.preferences.AppPreferences
import com.gallerymind.ai.data.preferences.UserSettings
import com.gallerymind.ai.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class ScanStageProgress(
    val stageIndex: Int, // 0..4
    val stageLabel: String,
    val fraction: Float,
)

data class SmartSearchResults(
    val photos: List<MediaItemEntity> = emptyList(),
    val screenshots: List<MediaItemEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val analyses: List<ScreenshotAnalysisEntity> = emptyList(),
    val savedTexts: List<SavedTextEntity> = emptyList(),
)

@Singleton
class GalleryMindRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val userProfileDao: UserProfileDao,
    private val mediaDao: MediaDao,
    private val albumDao: AlbumDao,
    private val analysisDao: AnalysisDao,
    private val taskDao: TaskDao,
    private val reminderDao: ReminderDao,
    private val eventDao: EventDao,
    private val groupDao: GroupDao,
    private val favouriteDao: FavouriteDao,
    private val notificationDao: NotificationDao,
    private val savedTextDao: SavedTextDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val revisionDao: RevisionDao,
    private val activityLogDao: ActivityLogDao,
    private val mediaStoreScanner: MediaStoreScanner,
    private val demoDataGenerator: DemoDataGenerator,
    private val preferences: AppPreferences,
    private val ocrEngine: OcrEngine,
    private val snapAction: SnapActionEngine,
    private val deadlineGuard: DeadlineGuardEngine,
    private val groupMind: GroupMindEngine,
    private val contextGuard: ContextGuardEngine,
    private val scheduleSense: ScheduleSenseEngine,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper,
    private val backendApiClient: BackendApiClient,
) {
    private val recomputeMutex = Mutex()

    // --- Flows ---
    val settings: Flow<UserSettings> = preferences.settings
    val profile: Flow<UserProfileEntity?> = userProfileDao.observeProfile()
    val allMedia: Flow<List<MediaItemEntity>> = mediaDao.observeAllActive()
    val screenshots: Flow<List<MediaItemEntity>> = mediaDao.observeScreenshots()
    val deletedMedia: Flow<List<MediaItemEntity>> = mediaDao.observeDeleted()
    val favouriteMedia: Flow<List<MediaItemEntity>> = mediaDao.observeFavourites()
    val photoCount: Flow<Int> = mediaDao.observePhotoCount()
    val screenshotCount: Flow<Int> = mediaDao.observeScreenshotCount()
    val totalMediaSizeBytes: Flow<Long> = mediaDao.observeTotalSizeBytes()
    val albums: Flow<List<AlbumEntity>> = albumDao.observeAlbums()
    val albumCrossRefs: Flow<List<AlbumMediaCrossRef>> = albumDao.observeAllCrossRefs()
    val allAnalyses: Flow<List<ScreenshotAnalysisEntity>> = analysisDao.observeAll()
    val analysedCount: Flow<Int> = analysisDao.observeCount()
    val activeSuggestionCount: Flow<Int> = analysisDao.observeActiveSuggestionCount()
    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val pinnedTasks: Flow<List<TaskEntity>> = taskDao.observePinned()
    val activeReminders: Flow<List<ReminderEntity>> = reminderDao.observeActive()
    val activeReminderCount: Flow<Int> = reminderDao.observeActiveCount()
    val events: Flow<List<EventEntity>> = eventDao.observeAll()
    val smartGroups: Flow<List<SmartGroupEntity>> = groupDao.observeGroups()
    val groupCrossRefs: Flow<List<GroupMediaCrossRef>> = groupDao.observeAllCrossRefs()
    val favourites: Flow<List<FavouriteEntity>> = favouriteDao.observeAll()
    val notifications: Flow<List<NotificationEntity>> = notificationDao.observeAll()
    val unreadNotificationCount: Flow<Int> = notificationDao.observeUnreadCount()
    val savedTexts: Flow<List<SavedTextEntity>> = savedTextDao.observeAll()
    val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()
    val revisions: Flow<List<DeadlineRevisionEntity>> = revisionDao.observeAll()
    val pendingRevisions: Flow<List<DeadlineRevisionEntity>> = revisionDao.observePending()

    fun observeActivityLast7Days(): Flow<List<ActivityLogEntity>> =
        activityLogDao.observeSince(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7))

    fun observeMediaById(id: Long): Flow<MediaItemEntity?> = mediaDao.observeById(id)
    fun observeAnalysisForMedia(mediaId: Long): Flow<ScreenshotAnalysisEntity?> = analysisDao.observeByMediaId(mediaId)
    fun observeTaskById(id: Long): Flow<TaskEntity?> = taskDao.observeById(id)
    fun observeRemindersForTask(taskId: Long): Flow<List<ReminderEntity>> = reminderDao.observeForTask(taskId)
    fun observeMediaInAlbum(albumId: Long): Flow<List<MediaItemEntity>> = albumDao.observeMediaInAlbum(albumId)
    fun observeMediaInGroup(groupId: Long): Flow<List<MediaItemEntity>> = groupDao.observeMediaForGroup(groupId)

    // --- Profile & Settings ---
    suspend fun completeOnboarding() = preferences.setOnboardingCompleted(true)

    suspend fun saveProfile(name: String, role: String, avatarUri: String? = null) {
        val current = userProfileDao.getProfile()
        val updated = UserProfileEntity(
            id = 1,
            displayName = name.trim(),
            role = role,
            avatarUri = avatarUri ?: current?.avatarUri,
            updatedAt = System.currentTimeMillis()
        )
        userProfileDao.upsert(updated)
        preferences.updatePersonalisation(name, role)
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setImageAnalysis(enabled: Boolean) = preferences.setImageAnalysis(enabled)
    suspend fun setTaskSuggestions(enabled: Boolean) = preferences.setTaskSuggestions(enabled)
    suspend fun setDeadlineDetection(enabled: Boolean) = preferences.setDeadlineDetection(enabled)
    suspend fun setDuplicateDetection(enabled: Boolean) = preferences.setDuplicateDetection(enabled)
    suspend fun setTaskReminders(enabled: Boolean) = preferences.setTaskReminders(enabled)
    suspend fun setDeadlineAlerts(enabled: Boolean) = preferences.setDeadlineAlerts(enabled)
    suspend fun setConflictAlerts(enabled: Boolean) = preferences.setConflictAlerts(enabled)
    suspend fun setHideSensitivePreviews(enabled: Boolean) = preferences.setHideSensitivePreviews(enabled)

    // --- MediaStore & Photo Picker ---
    suspend fun syncDeviceGallery(): Int = withContext(Dispatchers.IO) {
        val level = PermissionHelper.getMediaAccessLevel(context)
        if (level == MediaAccessLevel.NONE) return@withContext 0
        val scanned = mediaStoreScanner.scanDeviceImages()
        if (scanned.isNotEmpty()) {
            mediaDao.insertAll(scanned)
        }
        // Reconcile stale MediaStore rows when user granted full access (never touches PICKER/CAMERA/DEMO)
        if (level == MediaAccessLevel.FULL && scanned.isNotEmpty()) {
            val activeUris = scanned.map { it.contentUri }.toSet()
            val staleIds = mediaDao.getMediaStoreItems()
                .filter { it.contentUri !in activeUris }
                .map { it.id }
            if (staleIds.isNotEmpty()) {
                mediaDao.deleteByIds(staleIds)
            }
        }
        ensureDefaultAlbums()
        scanned.size
    }

    suspend fun importPickedUris(uris: List<Uri>, origin: String = "PICKER"): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        val imported = mutableListOf<MediaItemEntity>()
        for (uri in uris) {
            val existing = mediaDao.getByUri(uri.toString())
            if (existing != null) {
                imported.add(existing)
            } else {
                val item = mediaStoreScanner.buildMediaItemFromUri(uri, origin)
                val id = mediaDao.insert(item)
                val saved = if (id > 0) item.copy(id = id) else mediaDao.getByUri(uri.toString())
                if (saved != null) imported.add(saved)
            }
        }
        imported
    }

    fun createCaptureOutput(): Pair<File, Uri> = mediaStoreScanner.createCaptureFileAndUri()

    suspend fun getMediaById(id: Long): MediaItemEntity? = mediaDao.getById(id)

    suspend fun toggleMediaFavourite(mediaId: Long) {
        val item = mediaDao.getById(mediaId) ?: return
        val newFav = !item.isFavourite
        mediaDao.setFavourite(mediaId, newFav)
        val type = if (item.isScreenshot) "SCREENSHOT" else "PHOTO"
        if (newFav) {
            favouriteDao.upsert(
                FavouriteEntity(
                    itemType = type,
                    itemId = mediaId,
                    title = item.displayName,
                    subtitle = DateTimeUtils.formatShortDate(item.dateTaken),
                    mediaUri = item.contentUri
                )
            )
        } else {
            favouriteDao.remove(type, mediaId)
        }
    }

    suspend fun softDeleteMedia(mediaId: Long) = mediaDao.softDelete(mediaId)
    suspend fun restoreMedia(mediaId: Long) = mediaDao.restore(mediaId)

    // --- Virtual Albums ---
    suspend fun ensureDefaultAlbums() {
        val defaults = listOf(
            "Camera", "Screenshots", "Downloads", "Favourites",
            "Documents", "College Notes", "AI Organised", "Recently Deleted"
        )
        defaults.forEach { name ->
            albumDao.insert(AlbumEntity(name = name, isSystem = true))
        }
    }

    suspend fun createAlbum(name: String, selectedMediaIds: List<Long> = emptyList()): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val cover = selectedMediaIds.firstOrNull()?.let { mediaDao.getById(it)?.contentUri }
        val albumId = albumDao.insert(AlbumEntity(name = trimmed, isSystem = false, coverMediaUri = cover))
        if (albumId > 0) {
            selectedMediaIds.forEach { mid -> albumDao.addMedia(AlbumMediaCrossRef(albumId, mid)) }
        }
        return albumId
    }

    suspend fun renameAlbum(albumId: Long, newName: String) {
        val album = albumDao.getById(albumId) ?: return
        if (!album.isSystem && newName.isNotBlank()) {
            albumDao.update(album.copy(name = newName.trim()))
        }
    }

    suspend fun addMediaToAlbum(albumId: Long, mediaIds: List<Long>) {
        mediaIds.forEach { mid -> albumDao.addMedia(AlbumMediaCrossRef(albumId, mid)) }
        val album = albumDao.getById(albumId)
        if (album != null && album.coverMediaUri == null && mediaIds.isNotEmpty()) {
            mediaDao.getById(mediaIds.first())?.let {
                albumDao.update(album.copy(coverMediaUri = it.contentUri))
            }
        }
    }

    suspend fun removeMediaFromAlbum(albumId: Long, mediaId: Long) =
        albumDao.removeMedia(albumId, mediaId)

    // --- OCR + 5 AI Modules Pipeline ---
    suspend fun analyzeMedia(
        mediaId: Long,
        skipRecompute: Boolean = false,
        onProgress: (ScanStageProgress) -> Unit = {}
    ): Result<ScreenshotAnalysisEntity> = withContext(Dispatchers.IO) {
        val media = mediaDao.getById(mediaId)
            ?: return@withContext Result.failure(IllegalArgumentException("Image not found"))
        val settings = preferences.settings.first()
        if (!settings.imageAnalysisEnabled) {
            return@withContext Result.failure(IllegalStateException("Image analysis is disabled in Settings."))
        }

        onProgress(ScanStageProgress(0, "Reading image", 0.15f))
        val ocrResult = ocrEngine.processImage(media.contentUri)
        val ocr = ocrResult.getOrElse { return@withContext Result.failure(it) }

        onProgress(ScanStageProgress(1, "Recognising text", 0.42f))
        val normalized = snapAction.normalizeText(ocr.fullText)

        onProgress(ScanStageProgress(2, "Identifying important information", 0.65f))
        val sensitivity = contextGuard.scan(normalized)
        val extractedKeywords = groupMind.extractKeywords(normalized)

        onProgress(ScanStageProgress(3, "Detecting dates and tasks", 0.84f))
        val actionResult = snapAction.analyze(
            rawText = normalized,
            sourceTimestampMillis = media.dateTaken
        )

        onProgress(ScanStageProgress(4, "Preparing suggestions", 0.96f))
        val analysis = ScreenshotAnalysisEntity(
            mediaId = media.id,
            extractedText = ocr.fullText,
            normalizedText = normalized,
            imageLabels = ocr.imageLabels.joinToString(", "),
            detectedCategory = actionResult.category,
            suggestedTitle = actionResult.title,
            suggestedDescription = actionResult.description,
            suggestedPriority = actionResult.priority,
            detectedDeadlineMillis = if (settings.deadlineDetectionEnabled) actionResult.deadlineMillis else null,
            hasExplicitTime = actionResult.hasExplicitTime,
            hasAmbiguousDate = actionResult.hasAmbiguousDate,
            ambiguousDateNote = actionResult.ambiguousDateNote,
            highlightedDates = actionResult.highlightedDates.joinToString("|"),
            highlightedKeywords = actionResult.highlightedKeywords.joinToString("|"),
            hasSensitiveInfo = sensitivity.hasSensitiveInfo,
            sensitiveTypes = sensitivity.detectedTypes.joinToString(", "),
            isTaskSuggested = settings.taskSuggestionsEnabled && actionResult.isActionable,
            suggestionDismissed = false,
            keywords = extractedKeywords.joinToString(", "),
            analysedAt = System.currentTimeMillis()
        )
        val savedId = analysisDao.upsert(analysis)
        val persisted = analysis.copy(id = savedId)

        activityLogDao.insert(ActivityLogEntity(actionType = "SCAN", details = "Analysed ${media.displayName}"))

        if (persisted.isTaskSuggested) {
            val notifTitle = if (sensitivity.hasSensitiveInfo && settings.hideSensitivePreviews) {
                "New sensitive screenshot analysed"
            } else {
                "New task suggestion"
            }
            val notifBody = if (sensitivity.hasSensitiveInfo && settings.hideSensitivePreviews) {
                "Hidden by ContextGuard AI • Tap to review"
            } else {
                actionResult.title.ifBlank { "Review extracted screenshot" }
            }
            notificationDao.insert(
                NotificationEntity(
                    type = "SUGGESTION",
                    title = notifTitle,
                    subtitle = notifBody,
                    targetRoute = "snap_action",
                    targetId = media.id,
                    isRedacted = sensitivity.hasSensitiveInfo && settings.hideSensitivePreviews
                )
            )
        }

        // Update GroupMind clusters & Revised Notice detection
        if (!skipRecompute) {
            recomputeGroupsAndRevisions(settings)
        }

        onProgress(ScanStageProgress(4, "Complete", 1f))
        Result.success(persisted)
    }

    suspend fun batchAnalyzeUnanalysed(
        mediaIds: List<Long>? = null,
        onItemProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): Int = withContext(Dispatchers.IO) {
        val candidates = if (mediaIds != null) {
            mediaIds.mapNotNull { mediaDao.getById(it) }
        } else {
            mediaDao.getScreenshots().filter { analysisDao.getByMediaId(it.id) == null }
        }
        var succeeded = 0
        candidates.forEachIndexed { idx, media ->
            if (analyzeMedia(media.id, skipRecompute = true).isSuccess) succeeded++
            onItemProgress(idx + 1, candidates.size)
        }
        if (succeeded > 0) recomputeGroupsAndRevisions()
        succeeded
    }

    suspend fun updateAnalysisText(mediaId: Long, newText: String) {
        analysisDao.updateText(mediaId, newText, snapAction.normalizeText(newText))
    }

    suspend fun dismissSuggestion(mediaId: Long) = analysisDao.dismissSuggestion(mediaId)

    suspend fun saveExtractedText(mediaId: Long?, mediaUri: String?, title: String, content: String, isSensitive: Boolean) {
        savedTextDao.insert(
            SavedTextEntity(
                mediaId = mediaId,
                mediaUri = mediaUri,
                title = title.ifBlank { "Saved Text" },
                content = content,
                isSensitive = isSensitive
            )
        )
    }

    // --- GroupMind AI + Revised Notice Detection ---
    suspend fun recomputeGroupsAndRevisions(currentSettings: UserSettings? = null) = withContext(Dispatchers.IO) {
        recomputeMutex.withLock {
            val settings = currentSettings ?: preferences.settings.first()
            val analyses = analysisDao.getAll()
            val mediaMap = mediaDao.getAllActive().associateBy { it.id }
            val allTasks = taskDao.getAll()

            // Preserve user-renamed groups
            groupDao.clearAutoGroups()
            val userGroups = groupDao.getAllGroups().filter { it.isUserRenamed }
            val clusters = groupMind.clusterAnalyses(analyses)
            clusters.forEach { cluster ->
                if (userGroups.any { it.name.equals(cluster.suggestedName, ignoreCase = true) }) return@forEach
                val coverUri = cluster.mediaIds.firstOrNull()?.let { mediaMap[it]?.contentUri }
                val kwLower = cluster.keywords.map { it.lowercase() }
                val nameTokens = groupMind.tokenize(cluster.suggestedName)
                val relatedTaskCount = allTasks.count { task ->
                    val titleLower = task.title.lowercase()
                    val titleTokens = groupMind.tokenize(task.title).toSet()
                    task.sourceMediaId in cluster.mediaIds ||
                        (cluster.suggestedName.equals("Operating Systems", true) && titleLower.contains("os ")) ||
                        nameTokens.any { it in titleTokens } ||
                        kwLower.any { it.length >= 4 && titleLower.contains(it) }
                }
                val groupId = groupDao.insert(
                    SmartGroupEntity(
                        name = cluster.suggestedName,
                        keywords = cluster.keywords.joinToString(", "),
                        coverUri = coverUri,
                        taskCount = relatedTaskCount,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                cluster.mediaIds.forEach { mid ->
                    groupDao.insertCrossRef(GroupMediaCrossRef(groupId, mid, cluster.averageSimilarity))
                }
            }

            // Revised Notice detection (when duplicate detection toggle is enabled)
            if (settings.duplicateDetectionEnabled) {
                val candidates = groupMind.detectRevisedNotices(analyses)
                candidates.forEach { cand ->
                    val existing = revisionDao.findPair(cand.originalAnalysis.mediaId, cand.revisedAnalysis.mediaId)
                    if (existing == null) {
                        val origMedia = mediaMap[cand.originalAnalysis.mediaId] ?: return@forEach
                        val revMedia = mediaMap[cand.revisedAnalysis.mediaId] ?: return@forEach
                        val relatedTask = allTasks.firstOrNull {
                            it.sourceMediaId == origMedia.id ||
                                (it.title.isNotBlank() && groupMind.textSimilarity(it.title, cand.originalAnalysis.suggestedTitle) >= 0.4)
                        }
                        val isSensitive = cand.originalAnalysis.hasSensitiveInfo || cand.revisedAnalysis.hasSensitiveInfo
                        val revId = revisionDao.insert(
                            DeadlineRevisionEntity(
                                relatedTaskId = relatedTask?.id,
                                title = cand.originalAnalysis.suggestedTitle.ifBlank { "Updated Assignment" },
                                originalMediaId = origMedia.id,
                                originalMediaUri = origMedia.contentUri,
                                originalText = cand.originalAnalysis.normalizedText,
                                originalDeadlineMillis = cand.originalAnalysis.detectedDeadlineMillis ?: return@forEach,
                                revisedMediaId = revMedia.id,
                                revisedMediaUri = revMedia.contentUri,
                                revisedText = cand.revisedAnalysis.normalizedText,
                                revisedDeadlineMillis = cand.revisedAnalysis.detectedDeadlineMillis ?: return@forEach,
                                similarityScore = cand.similarityScore,
                                status = "PENDING"
                            )
                        )
                        val (notifTitle, notifBody) = contextGuard.redactForNotification(
                            "Revised deadline found",
                            "${cand.originalAnalysis.suggestedTitle} • Compare notices",
                            isSensitive = isSensitive,
                            hideEnabled = settings.hideSensitivePreviews
                        )
                        notificationDao.insert(
                            NotificationEntity(
                                type = "REVISED",
                                title = notifTitle,
                                subtitle = notifBody,
                                targetRoute = "revised_notice",
                                targetId = revId,
                                isRedacted = isSensitive && settings.hideSensitivePreviews
                            )
                        )
                        if (settings.deadlineAlertsEnabled) {
                            notificationHelper.postNotification(
                                notificationId = 7000 + revId.toInt(),
                                channelId = NotificationHelper.CHANNEL_INSIGHTS,
                                title = notifTitle,
                                body = notifBody,
                                route = "revised_notice",
                                targetId = revId,
                                isSensitiveRedacted = isSensitive && settings.hideSensitivePreviews
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun renameGroup(groupId: Long, newName: String) {
        val group = groupDao.getById(groupId) ?: return
        if (newName.isNotBlank()) {
            groupDao.update(group.copy(name = newName.trim(), isUserRenamed = true, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun mergeGroups(sourceGroupId: Long, targetGroupId: Long) {
        if (sourceGroupId == targetGroupId) return
        val source = groupDao.getById(sourceGroupId) ?: return
        val target = groupDao.getById(targetGroupId) ?: return
        val refs = groupDao.observeAllCrossRefs().first().filter { it.groupId == sourceGroupId }
        refs.forEach { ref ->
            groupDao.insertCrossRef(GroupMediaCrossRef(targetGroupId, ref.mediaId, ref.similarityScore))
        }
        groupDao.update(target.copy(taskCount = target.taskCount + source.taskCount, isUserRenamed = true, updatedAt = System.currentTimeMillis()))
        groupDao.delete(source)
    }

    suspend fun resolveRevision(revisionId: Long, action: String) {
        val rev = revisionDao.getById(revisionId) ?: return
        when (action) {
            "UPDATED" -> {
                val existingTask = rev.relatedTaskId?.let { taskDao.getById(it) }
                    ?: taskDao.getAll().firstOrNull {
                        it.sourceMediaId == rev.originalMediaId ||
                            groupMind.textSimilarity(it.title, rev.title) >= 0.4
                    }
                if (existingTask != null) {
                    taskDao.updateDeadline(existingTask.id, rev.revisedDeadlineMillis)
                    // Reschedule active reminders to match revised deadline
                    val activeReminders = reminderDao.getActiveForTask(existingTask.id)
                    activeReminders.forEach { rem ->
                        reminderScheduler.cancel(rem)
                        val newTrigger = deadlineGuard.computeTriggerMillis(rev.revisedDeadlineMillis, rem.offsetLabel)
                        val updatedRem = rem.copy(triggerAtMillis = newTrigger, isTriggered = false)
                        reminderDao.update(updatedRem)
                        reminderScheduler.schedule(updatedRem)
                    }
                } else {
                    createTask(
                        TaskEntity(
                            title = rev.title,
                            description = rev.revisedText.take(160),
                            category = "Education",
                            priority = "High",
                            dueDateMillis = rev.revisedDeadlineMillis,
                            sourceMediaId = rev.revisedMediaId,
                            sourceMediaUri = rev.revisedMediaUri,
                            reminderLabel = "1 day before"
                        )
                    )
                }
            }
            "SEPARATED" -> {
                createTask(
                    TaskEntity(
                        title = "${rev.title} (Revised)",
                        description = rev.revisedText.take(160),
                        category = "Education",
                        priority = "High",
                        dueDateMillis = rev.revisedDeadlineMillis,
                        sourceMediaId = rev.revisedMediaId,
                        sourceMediaUri = rev.revisedMediaUri,
                        reminderLabel = "1 day before"
                    )
                )
            }
        }
        revisionDao.update(rev.copy(status = action, resolvedAt = System.currentTimeMillis()))
        activityLogDao.insert(ActivityLogEntity(actionType = "REVISION_RESOLVED", details = "$action: ${rev.title}"))
    }

    // --- Tasks & Reminders ---
    suspend fun createTask(task: TaskEntity): Long {
        val now = System.currentTimeMillis()
        val id = taskDao.insert(task.copy(createdAt = now, updatedAt = now))
        activityLogDao.insert(ActivityLogEntity(actionType = "TASK_CREATED", details = task.title))
        if (task.reminderLabel != "None" && task.dueDateMillis != null && task.dueDateMillis > now + 60_000L) {
            val rawTrigger = deadlineGuard.computeTriggerMillis(task.dueDateMillis, task.reminderLabel)
            val (effectiveLabel, effectiveTrigger) = when {
                rawTrigger > now + 30_000L -> task.reminderLabel to rawTrigger
                task.dueDateMillis > now + 15L * 60_000L -> "10 minutes before" to (task.dueDateMillis - 10L * 60_000L)
                else -> task.reminderLabel to -1L
            }
            if (effectiveTrigger > now + 30_000L) {
                saveReminder(
                    taskId = id,
                    offsetLabel = effectiveLabel,
                    triggerAtMillis = effectiveTrigger,
                    repeatRule = "Once",
                    notificationsEnabled = true
                )
            }
        }
        return id
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.update(task.copy(updatedAt = System.currentTimeMillis()))
        if (task.dueDateMillis != null) {
            reminderDao.getActiveForTask(task.id).forEach { rem ->
                reminderScheduler.cancel(rem)
                val newTrigger = deadlineGuard.computeTriggerMillis(task.dueDateMillis, rem.offsetLabel)
                val updated = rem.copy(triggerAtMillis = newTrigger, isTriggered = false)
                reminderDao.update(updated)
                reminderScheduler.schedule(updated)
            }
        }
    }

    suspend fun toggleTaskCompleted(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        val newDone = !task.isCompleted
        taskDao.setCompleted(taskId, newDone, if (newDone) System.currentTimeMillis() else null)
        if (newDone) {
            reminderDao.getActiveForTask(taskId).forEach { reminderScheduler.cancel(it) }
            reminderDao.cancelForTask(taskId)
            activityLogDao.insert(ActivityLogEntity(actionType = "TASK_COMPLETED", details = task.title))
            notificationDao.insert(
                NotificationEntity(
                    type = "COMPLETED",
                    title = "Task completed",
                    subtitle = task.title,
                    targetRoute = "tasks",
                    targetId = taskId
                )
            )
        } else if (task.reminderLabel != "None" && task.dueDateMillis != null) {
            // Re-arm future reminder when user reopens a task
            val triggerAt = deadlineGuard.computeTriggerMillis(task.dueDateMillis, task.reminderLabel)
            if (triggerAt > System.currentTimeMillis() + 30_000L) {
                saveReminder(taskId, task.reminderLabel, triggerAt, "Once", true)
            }
        }
    }

    suspend fun toggleTaskPinned(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        val newPinned = !task.isPinned
        taskDao.setPinned(taskId, newPinned)
        if (newPinned) {
            favouriteDao.upsert(
                FavouriteEntity(
                    itemType = "TASK",
                    itemId = taskId,
                    title = task.title,
                    subtitle = task.category
                )
            )
        } else {
            favouriteDao.remove("TASK", taskId)
        }
    }

    suspend fun deleteTask(taskId: Long) {
        reminderDao.getActiveForTask(taskId).forEach { reminderScheduler.cancel(it) }
        reminderDao.cancelForTask(taskId)
        taskDao.deleteById(taskId)
    }

    suspend fun saveReminder(
        taskId: Long,
        offsetLabel: String,
        triggerAtMillis: Long,
        repeatRule: String,
        notificationsEnabled: Boolean,
    ): Long {
        // Cancel existing active reminders for same task to prevent duplicate alerts
        reminderDao.getActiveForTask(taskId).forEach { reminderScheduler.cancel(it) }
        reminderDao.cancelForTask(taskId)

        val entity = ReminderEntity(
            taskId = taskId,
            offsetLabel = offsetLabel,
            triggerAtMillis = triggerAtMillis,
            repeatRule = repeatRule,
            notificationsEnabled = notificationsEnabled,
            requestCode = 0
        )
        val id = reminderDao.insert(entity)
        val uniqueRequestCode = (id.toInt() and 0x0FFFFFFF) + 10_000
        val saved = entity.copy(id = id, requestCode = uniqueRequestCode)
        reminderDao.update(saved)
        if (notificationsEnabled && triggerAtMillis > System.currentTimeMillis() + 30_000L) {
            reminderScheduler.schedule(saved)
        }
        taskDao.getById(taskId)?.let {
            taskDao.update(it.copy(reminderLabel = offsetLabel, updatedAt = System.currentTimeMillis()))
        }
        activityLogDao.insert(ActivityLogEntity(actionType = "REMINDER_SET", details = offsetLabel))
        return id
    }

    // --- Calendar & ScheduleSense AI ---
    suspend fun addEvent(event: EventEntity): List<ScheduleConflict> {
        eventDao.insert(event)
        val allEvents = eventDao.getAll()
        val allTasks = taskDao.getPending()
        val conflicts = scheduleSense.detectConflicts(allEvents, allTasks)
        val settings = preferences.settings.first()
        if (conflicts.isNotEmpty() && settings.conflictAlertsEnabled) {
            val latest = conflicts.first()
            notificationDao.insert(
                NotificationEntity(
                    type = "CONFLICT",
                    title = "Schedule conflict detected",
                    subtitle = "${latest.first.title} & ${latest.second.title} (${latest.overlapMinutes}m overlap)",
                    targetRoute = "schedule_sense"
                )
            )
        }
        return conflicts
    }

    suspend fun rescheduleEvent(eventId: Long, newStartMillis: Long, newEndMillis: Long) {
        val ev = eventDao.getById(eventId) ?: return
        eventDao.update(ev.copy(startMillis = newStartMillis, endMillis = newEndMillis))
    }

    suspend fun deleteEvent(event: EventEntity) = eventDao.delete(event)

    fun detectConflicts(events: List<EventEntity>, tasks: List<TaskEntity>): List<ScheduleConflict> =
        scheduleSense.detectConflicts(events, tasks)

    // --- Smart Search (Room FTS4 + fallback LIKE) ---
    suspend fun smartSearch(rawQuery: String): SmartSearchResults = withContext(Dispatchers.IO) {
        val q = rawQuery.trim()
        if (q.isEmpty()) return@withContext SmartSearchResults()
        searchHistoryDao.upsert(SearchHistoryEntity(query = q, searchedAt = System.currentTimeMillis()))

        val ftsToken = q.split(Regex("\\s+"))
            .map { it.replace(Regex("[^A-Za-z0-9]"), "") }
            .filter { it.isNotBlank() }
            .joinToString(" ") { "$it*" }

        val analysesByText = runCatching {
            if (ftsToken.isNotBlank()) analysisDao.searchFts(ftsToken) else emptyList()
        }.getOrDefault(emptyList()).ifEmpty { analysisDao.searchLike(q) }
        val analysesByDate = analysisDao.getAll().filter { a ->
            a.detectedDeadlineMillis?.let {
                DateTimeUtils.formatFullDate(it).contains(q, true) ||
                    DateTimeUtils.formatShortDate(it).contains(q, true)
            } == true || a.highlightedDates.contains(q, true)
        }
        val analyses = (analysesByText + analysesByDate).distinctBy { it.id }

        val tasksByText = runCatching {
            if (ftsToken.isNotBlank()) taskDao.searchFts(ftsToken) else emptyList()
        }.getOrDefault(emptyList()).ifEmpty { taskDao.searchLike(q) }
        val tasksByDate = taskDao.getAll().filter { t ->
            t.dueDateMillis?.let {
                DateTimeUtils.formatFullDate(it).contains(q, true) ||
                    DateTimeUtils.formatShortDate(it).contains(q, true)
            } == true
        }
        val tasksFound = (tasksByText + tasksByDate).distinctBy { it.id }

        val matchingMediaIds = analyses.map { it.mediaId }.toSet()
        val allActive = mediaDao.getAllActive()
        val nameMatches = mediaDao.searchByName(q)
        val matchedMedia = (nameMatches + allActive.filter { it.id in matchingMediaIds }).distinctBy { it.id }

        val savedMatches = savedTextDao.observeAll().first().filter {
            it.title.contains(q, ignoreCase = true) || it.content.contains(q, ignoreCase = true)
        }

        SmartSearchResults(
            photos = matchedMedia.filter { !it.isScreenshot },
            screenshots = matchedMedia.filter { it.isScreenshot },
            tasks = tasksFound,
            analyses = analyses,
            savedTexts = savedMatches
        )
    }

    // --- Notifications, Favourites & ContextGuard Cleanup ---
    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()
    suspend fun markNotificationRead(id: Long) = notificationDao.markRead(id)
    suspend fun deleteNotification(id: Long) = notificationDao.deleteById(id)

    suspend fun removeFavourite(fav: FavouriteEntity) {
        favouriteDao.removeById(fav.id)
        when (fav.itemType) {
            "PHOTO", "SCREENSHOT" -> mediaDao.setFavourite(fav.itemId, false)
            "TASK" -> taskDao.setPinned(fav.itemId, false)
        }
    }

    suspend fun clearExtractedTextOnly() {
        analysisDao.clearExtractedTextOnly()
        savedTextDao.clearAll()
    }

    suspend fun deleteAnalysisHistoryPreservingPhotos() {
        analysisDao.clearAll()
        groupDao.deleteAll()
        revisionDao.clearAll()
        savedTextDao.clearAll()
        activityLogDao.clearAll()
        notificationDao.deleteByTypes(listOf("SUGGESTION", "REVISED"))
    }

    // --- Explicitly-Labelled Optional Demo Mode ---
    suspend fun loadDemoDataset() = withContext(Dispatchers.IO) {
        ensureDefaultAlbums()
        val generated = demoDataGenerator.generateSampleMedia()
        mediaDao.insertAll(generated.items)

        // Add overlapping sample calendar events for ScheduleSense AI demo
        val today = LocalDate.now()
        if (eventDao.getAll().isEmpty()) {
            eventDao.insert(
                EventEntity(
                    title = "Project Meeting",
                    description = "Sprint progress review with mentor",
                    category = "Meetings",
                    startMillis = DateTimeUtils.toEpochMillis(today, LocalTime.of(10, 0)),
                    endMillis = DateTimeUtils.toEpochMillis(today, LocalTime.of(11, 0)),
                    colorHex = 0xFF2563EB
                )
            )
            eventDao.insert(
                EventEntity(
                    title = "Technical Seminar",
                    description = "AI Systems talk in Auditorium",
                    category = "Events",
                    startMillis = DateTimeUtils.toEpochMillis(today, LocalTime.of(10, 30)),
                    endMillis = DateTimeUtils.toEpochMillis(today, LocalTime.of(11, 30)),
                    colorHex = 0xFF7C3AED
                )
            )
        }

        // Run REAL ML Kit OCR on generated sample PNG screenshots once (single recompute pass at end!)
        val demoScreenshots = mediaDao.getScreenshots().filter { it.isDemo }
        demoScreenshots.forEach { analyzeMedia(it.id, skipRecompute = true) }

        // Create initial task from original CV screenshot if none exist
        if (taskDao.getAll().isEmpty()) {
            val cvOrig = demoScreenshots.firstOrNull { it.displayName.contains("Original") }
            val proj = demoScreenshots.firstOrNull { it.displayName.contains("Project_Review") }
            createTask(
                TaskEntity(
                    title = "Computer Vision Assignment",
                    description = "Upload the edge detection examples to the class portal.",
                    category = "Education",
                    priority = "High",
                    dueDateMillis = DateTimeUtils.toEpochMillis(today.plusDays(1), LocalTime.of(17, 0)),
                    sourceMediaId = cvOrig?.id,
                    sourceMediaUri = cvOrig?.contentUri,
                    reminderLabel = "1 day before",
                    notes = "Include Canny and Sobel comparisons."
                )
            )
            createTask(
                TaskEntity(
                    title = "Prepare Review Slides",
                    description = "Finalize architecture slides for mentor meeting.",
                    category = "Project",
                    priority = "Medium",
                    dueDateMillis = DateTimeUtils.toEpochMillis(today.plusDays(3), LocalTime.of(14, 0)),
                    sourceMediaId = proj?.id,
                    sourceMediaUri = proj?.contentUri,
                    reminderLabel = "1 day before"
                )
            )
            createTask(
                TaskEntity(
                    title = "OS Lab Record",
                    description = "Submit semaphore and scheduling lab record.",
                    category = "Education",
                    priority = "High",
                    dueDateMillis = DateTimeUtils.toEpochMillis(today.minusDays(1), LocalTime.of(16, 0)),
                    reminderLabel = "None"
                )
            )
        }
        recomputeGroupsAndRevisions()
        preferences.setDemoModeLoaded(true)
    }

    suspend fun clearDemoData() = withContext(Dispatchers.IO) {
        mediaDao.deleteDemoItems()
        revisionDao.deleteOrphaned()
        preferences.setDemoModeLoaded(false)
        recomputeGroupsAndRevisions()
    }

    fun getAnalysisStorageBytes(): Long {
        val dbFile = context.getDatabasePath(com.gallerymind.ai.data.database.GalleryMindDatabase.DATABASE_NAME)
        val cacheDir = File(context.cacheDir, "captures")
        val cacheSize = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return (if (dbFile.exists()) dbFile.length() else 0L) + cacheSize
    }

    // --- Opt-in Secure Backend Sync & Optional Gemini Enhancement ---
    suspend fun setBackendEnabled(enabled: Boolean) = preferences.setBackendEnabled(enabled)
    suspend fun setBackendUrl(url: String) = preferences.setBackendUrl(url)
    suspend fun setCloudAiConsent(granted: Boolean) = preferences.setCloudAiConsent(granted)

    suspend fun checkBackendHealth(url: String): Result<BackendHealth> =
        backendApiClient.checkHealth(url)

    suspend fun connectBackendDevice(url: String): Result<String> {
        val s = preferences.settings.first()
        val p = userProfileDao.getProfile()
        val deviceId = s.backendDeviceId.ifBlank { "gm-${java.util.UUID.randomUUID()}" }
        return backendApiClient.registerDevice(
            baseUrl = url,
            deviceId = deviceId,
            displayName = p?.displayName ?: s.displayName,
            role = p?.role ?: s.role
        ).map { auth ->
            preferences.setBackendUrl(url)
            preferences.saveBackendAuth(auth.deviceId, auth.token)
            preferences.setBackendEnabled(true)
            auth.deviceId
        }
    }

    suspend fun syncWithBackend(): Result<String> = withContext(Dispatchers.IO) {
        val s = preferences.settings.first()
        if (!s.backendEnabled || s.backendToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Connect to a backend in Settings first."))
        }
        val localTasks = taskDao.getAll()
        val localEvents = eventDao.getAll()
        backendApiClient.sync(
            baseUrl = s.backendUrl,
            token = s.backendToken,
            lastSyncedAtMillis = s.lastSyncedAtMillis,
            tasks = localTasks,
            events = localEvents
        ).map { syncRes ->
            // Merge server updates cleanly via last-write-wins timestamp check
            val localTaskMap = localTasks.associateBy { it.id }
            syncRes.serverTasks.forEach { st ->
                val local = localTaskMap[st.id]
                if (local == null || st.updatedAt > local.updatedAt) {
                    taskDao.insert(st)
                }
            }
            val localEventMap = localEvents.associateBy { it.id }
            syncRes.serverEvents.forEach { se ->
                val local = localEventMap[se.id]
                if (local == null || se.createdAt > local.createdAt) {
                    eventDao.insert(se)
                }
            }
            preferences.setLastSyncedAt(syncRes.serverTimeMillis)
            "Synced ${syncRes.mergedTaskCount} tasks & ${syncRes.mergedEventCount} events"
        }
    }

    suspend fun enhanceAnalysisWithBackend(mediaId: Long): Result<String> = withContext(Dispatchers.IO) {
        val s = preferences.settings.first()
        if (!s.backendEnabled || s.backendToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Backend sync is not connected."))
        }
        if (!s.cloudAiConsent) {
            return@withContext Result.failure(IllegalStateException("Enable explicit Cloud AI consent in Settings first."))
        }
        val existing = analysisDao.getByMediaId(mediaId)
            ?: return@withContext Result.failure(IllegalStateException("Run on-device OCR first."))
        val safeText = contextGuard.maskSensitiveText(existing.normalizedText)
        val media = mediaDao.getById(mediaId)
        backendApiClient.enhanceWithAi(
            baseUrl = s.backendUrl,
            token = s.backendToken,
            ocrText = safeText,
            referenceTimestampMillis = media?.dateTaken ?: System.currentTimeMillis(),
            consentGranted = true
        ).map { ai ->
            val updatedDeadline = runCatching {
                val dateStr = ai.deadlineIsoDate ?: return@runCatching existing.detectedDeadlineMillis
                val d = java.time.LocalDate.parse(dateStr)
                val t = ai.deadlineTime24h?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
                    ?: java.time.LocalTime.of(9, 0)
                DateTimeUtils.toEpochMillis(d, t)
            }.getOrDefault(existing.detectedDeadlineMillis)
            analysisDao.upsert(
                existing.copy(
                    suggestedTitle = ai.title.ifBlank { existing.suggestedTitle },
                    suggestedDescription = ai.description.ifBlank { existing.suggestedDescription },
                    detectedCategory = ai.category.ifBlank { existing.detectedCategory },
                    suggestedPriority = ai.priority.ifBlank { existing.suggestedPriority },
                    detectedDeadlineMillis = updatedDeadline,
                    hasExplicitTime = ai.deadlineTime24h != null || existing.hasExplicitTime
                )
            )
            val redactedNote = if (ai.sensitiveRedacted) " (sensitive info redacted)" else ""
            "Enhanced via ${ai.provider}$redactedNote"
        }
    }
}
