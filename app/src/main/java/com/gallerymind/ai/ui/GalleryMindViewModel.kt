package com.gallerymind.ai.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gallerymind.ai.ai.deadlineguard.DeadlineGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineUrgency
import com.gallerymind.ai.ai.deadlineguard.TaskUrgencyInfo
import com.gallerymind.ai.ai.schedulesense.ScheduleConflict
import com.gallerymind.ai.ai.schedulesense.ScheduleSenseEngine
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
import com.gallerymind.ai.data.preferences.UserSettings
import com.gallerymind.ai.data.repository.GalleryMindRepository
import com.gallerymind.ai.data.repository.ScanStageProgress
import com.gallerymind.ai.data.repository.SmartSearchResults
import com.gallerymind.ai.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ScanUiState(
    val mediaId: Long? = null,
    val isScanning: Boolean = false,
    val progress: ScanStageProgress = ScanStageProgress(0, "Reading image", 0f),
    val result: ScreenshotAnalysisEntity? = null,
    val error: String? = null,
)

data class BatchScanState(
    val isRunning: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
)

data class TaskStats(
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val overdue: Int = 0,
    val upcomingDeadlines: Int = 0,
)

@HiltViewModel
class GalleryMindViewModel @Inject constructor(
    private val repository: GalleryMindRepository,
    val deadlineGuard: DeadlineGuardEngine,
    val scheduleSense: ScheduleSenseEngine,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settings.stateIn(
        viewModelScope, SharingStarted.Eagerly, UserSettings()
    )
    val profile: StateFlow<UserProfileEntity?> = repository.profile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )
    val allMedia: StateFlow<List<MediaItemEntity>> = repository.allMedia.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val screenshots: StateFlow<List<MediaItemEntity>> = repository.screenshots.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val deletedMedia: StateFlow<List<MediaItemEntity>> = repository.deletedMedia.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val photoCount: StateFlow<Int> = repository.photoCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val screenshotCount: StateFlow<Int> = repository.screenshotCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val totalMediaSizeBytes: StateFlow<Long> = repository.totalMediaSizeBytes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0L
    )
    val albums: StateFlow<List<AlbumEntity>> = repository.albums.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val albumCrossRefs: StateFlow<List<AlbumMediaCrossRef>> = repository.albumCrossRefs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val analyses: StateFlow<List<ScreenshotAnalysisEntity>> = repository.allAnalyses.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val analysedMap: StateFlow<Map<Long, ScreenshotAnalysisEntity>> = analyses.map { list ->
        list.associateBy { it.mediaId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val analysedCount: StateFlow<Int> = repository.analysedCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val activeSuggestionCount: StateFlow<Int> = repository.activeSuggestionCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val tasks: StateFlow<List<TaskEntity>> = repository.tasks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val evaluatedTasks: StateFlow<List<TaskUrgencyInfo>> = tasks.map { list ->
        deadlineGuard.evaluateAll(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taskStats: StateFlow<TaskStats> = evaluatedTasks.map { evals ->
        val total = evals.size
        val completed = evals.count { it.urgency == DeadlineUrgency.COMPLETED }
        val overdue = evals.count { it.urgency == DeadlineUrgency.OVERDUE }
        val pending = total - completed
        val upcomingDeadlines = evals.count {
            it.urgency == DeadlineUrgency.CRITICAL || it.urgency == DeadlineUrgency.SOON || it.urgency == DeadlineUrgency.OVERDUE
        }
        TaskStats(total, completed, pending, overdue, upcomingDeadlines)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TaskStats())

    val activeReminders: StateFlow<List<ReminderEntity>> = repository.activeReminders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val activeReminderCount: StateFlow<Int> = repository.activeReminderCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val events: StateFlow<List<EventEntity>> = repository.events.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val scheduleConflicts: StateFlow<List<ScheduleConflict>> = combine(events, tasks) { evs, tks ->
        repository.detectConflicts(evs, tks)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartGroups: StateFlow<List<SmartGroupEntity>> = repository.smartGroups.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val groupCrossRefs: StateFlow<List<GroupMediaCrossRef>> = repository.groupCrossRefs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val favourites: StateFlow<List<FavouriteEntity>> = repository.favourites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )
    val savedTexts: StateFlow<List<SavedTextEntity>> = repository.savedTexts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val revisions: StateFlow<List<DeadlineRevisionEntity>> = repository.revisions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val pendingRevisions: StateFlow<List<DeadlineRevisionEntity>> = repository.pendingRevisions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val activityLogs: StateFlow<List<ActivityLogEntity>> = repository.observeActivityLast7Days().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    // UI Transient states
    private val _selectedAlbumFilter = MutableStateFlow<String?>(null)
    val selectedAlbumFilter: StateFlow<String?> = _selectedAlbumFilter.asStateFlow()

    private val _selectedScanMediaId = MutableStateFlow<Long?>(null)
    val selectedScanMediaId: StateFlow<Long?> = _selectedScanMediaId.asStateFlow()

    private val _scanState = MutableStateFlow(ScanUiState())
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()
    private var scanJob: Job? = null

    private val _batchScanState = MutableStateFlow(BatchScanState())
    val batchScanState: StateFlow<BatchScanState> = _batchScanState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow(SmartSearchResults())
    val searchResults: StateFlow<SmartSearchResults> = _searchResults.asStateFlow()

    private val _isSyncingGallery = MutableStateFlow(false)
    val isSyncingGallery: StateFlow<Boolean> = _isSyncingGallery.asStateFlow()

    private val _isLoadingDemo = MutableStateFlow(false)
    val isLoadingDemo: StateFlow<Boolean> = _isLoadingDemo.asStateFlow()

    private val _isSyncingBackend = MutableStateFlow(false)
    val isSyncingBackend: StateFlow<Boolean> = _isSyncingBackend.asStateFlow()

    private val _backendStatusText = MutableStateFlow<String?>(null)
    val backendStatusText: StateFlow<String?> = _backendStatusText.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _pendingSharedMediaId = MutableStateFlow<Long?>(null)
    val pendingSharedMediaId: StateFlow<Long?> = _pendingSharedMediaId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultAlbums()
            syncGallery()
        }
    }

    fun emitMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun setAlbumFilter(albumName: String?) {
        _selectedAlbumFilter.value = albumName
    }

    fun selectMediaForScan(mediaId: Long?) {
        _selectedScanMediaId.value = mediaId
    }

    // --- Onboarding & Profile ---
    fun completeOnboarding() = viewModelScope.launch {
        repository.completeOnboarding()
    }

    fun saveProfile(name: String, role: String, avatarUri: String? = null) = viewModelScope.launch {
        repository.saveProfile(name, role, avatarUri)
        emitMessage("Profile saved on this device")
    }

    // --- Settings ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setImageAnalysis(enabled: Boolean) = viewModelScope.launch { repository.setImageAnalysis(enabled) }
    fun setTaskSuggestions(enabled: Boolean) = viewModelScope.launch { repository.setTaskSuggestions(enabled) }
    fun setDeadlineDetection(enabled: Boolean) = viewModelScope.launch { repository.setDeadlineDetection(enabled) }
    fun setDuplicateDetection(enabled: Boolean) = viewModelScope.launch { repository.setDuplicateDetection(enabled) }
    fun setTaskReminders(enabled: Boolean) = viewModelScope.launch { repository.setTaskReminders(enabled) }
    fun setDeadlineAlerts(enabled: Boolean) = viewModelScope.launch { repository.setDeadlineAlerts(enabled) }
    fun setConflictAlerts(enabled: Boolean) = viewModelScope.launch { repository.setConflictAlerts(enabled) }
    fun setHideSensitivePreviews(enabled: Boolean) = viewModelScope.launch { repository.setHideSensitivePreviews(enabled) }

    // --- Gallery & Media ---
    fun syncGallery() = viewModelScope.launch {
        _isSyncingGallery.value = true
        runCatching { repository.syncDeviceGallery() }
        _isSyncingGallery.value = false
    }

    fun importPickedUris(uris: List<Uri>, onImported: (List<MediaItemEntity>) -> Unit = {}) = viewModelScope.launch {
        if (uris.isEmpty()) return@launch
        val items = repository.importPickedUris(uris, "PICKER")
        if (items.isNotEmpty()) {
            _selectedScanMediaId.value = items.first().id
            emitMessage("${items.size} ${if (items.size == 1) "image" else "images"} added")
        }
        onImported(items)
    }

    fun handleIncomingShareIntent(uri: Uri) = viewModelScope.launch {
        val items = repository.importPickedUris(listOf(uri), "PICKER")
        items.firstOrNull()?.let {
            _selectedScanMediaId.value = it.id
            _pendingSharedMediaId.value = it.id
        }
    }

    fun consumePendingSharedMedia() {
        _pendingSharedMediaId.value = null
    }

    fun createCaptureOutput(): Pair<File, Uri> = repository.createCaptureOutput()

    fun registerCapturedImage(uri: Uri, onReady: (Long) -> Unit) = viewModelScope.launch {
        val imported = repository.importPickedUris(listOf(uri), "CAMERA")
        imported.firstOrNull()?.let {
            _selectedScanMediaId.value = it.id
            onReady(it.id)
        }
    }

    fun toggleMediaFavourite(mediaId: Long) = viewModelScope.launch {
        repository.toggleMediaFavourite(mediaId)
    }

    fun softDeleteMedia(mediaId: Long) = viewModelScope.launch {
        repository.softDeleteMedia(mediaId)
        emitMessage("Moved to Recently Deleted")
    }

    fun restoreMedia(mediaId: Long) = viewModelScope.launch {
        repository.restoreMedia(mediaId)
        emitMessage("Image restored")
    }

    fun createAlbum(name: String, selectedIds: List<Long> = emptyList()) = viewModelScope.launch {
        val id = repository.createAlbum(name, selectedIds)
        if (id > 0) emitMessage("Album \"$name\" created")
    }

    fun renameAlbum(albumId: Long, newName: String) = viewModelScope.launch {
        repository.renameAlbum(albumId, newName)
        emitMessage("Album renamed")
    }

    fun addMediaToAlbum(albumId: Long, mediaIds: List<Long>) = viewModelScope.launch {
        repository.addMediaToAlbum(albumId, mediaIds)
        emitMessage("Added to album")
    }

    fun removeMediaFromAlbum(albumId: Long, mediaId: Long) = viewModelScope.launch {
        repository.removeMediaFromAlbum(albumId, mediaId)
    }

    // --- OCR & AI Scanning ---
    fun startScan(mediaId: Long, onSuccess: (Long) -> Unit = {}) {
        scanJob?.cancel()
        _scanState.value = ScanUiState(
            mediaId = mediaId,
            isScanning = true,
            progress = ScanStageProgress(0, "Reading image", 0.08f)
        )
        scanJob = viewModelScope.launch {
            val result = repository.analyzeMedia(mediaId) { stage ->
                _scanState.value = _scanState.value.copy(progress = stage)
            }
            result.onSuccess { analysis ->
                _scanState.value = ScanUiState(
                    mediaId = mediaId,
                    isScanning = false,
                    progress = ScanStageProgress(4, "Complete", 1f),
                    result = analysis,
                    error = null
                )
                onSuccess(mediaId)
            }.onFailure { err ->
                _scanState.value = ScanUiState(
                    mediaId = mediaId,
                    isScanning = false,
                    progress = _scanState.value.progress,
                    error = err.message ?: "Unable to analyse this image."
                )
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        _scanState.value = _scanState.value.copy(isScanning = false)
    }

    fun batchAnalyze(mediaIds: List<Long>? = null) = viewModelScope.launch {
        if (_batchScanState.value.isRunning) return@launch
        _batchScanState.value = BatchScanState(isRunning = true, done = 0, total = mediaIds?.size ?: 0)
        val count = repository.batchAnalyzeUnanalysed(mediaIds) { done, total ->
            _batchScanState.value = BatchScanState(isRunning = true, done = done, total = total)
        }
        _batchScanState.value = BatchScanState(isRunning = false, done = count, total = count)
        emitMessage("Analysed $count ${if (count == 1) "screenshot" else "screenshots"}")
    }

    fun updateAnalysisText(mediaId: Long, newText: String) = viewModelScope.launch {
        repository.updateAnalysisText(mediaId, newText)
        emitMessage("Extracted text updated")
    }

    fun dismissSuggestion(mediaId: Long) = viewModelScope.launch {
        repository.dismissSuggestion(mediaId)
    }

    fun saveExtractedText(mediaId: Long?, mediaUri: String?, title: String, content: String, isSensitive: Boolean) = viewModelScope.launch {
        repository.saveExtractedText(mediaId, mediaUri, title, content, isSensitive)
        emitMessage("Saved to Favourites")
    }

    // --- Tasks & Reminders ---
    fun createTask(task: TaskEntity, onCreated: (Long) -> Unit = {}) = viewModelScope.launch {
        val id = repository.createTask(task)
        onCreated(id)
    }

    fun updateTask(task: TaskEntity, onUpdated: () -> Unit = {}) = viewModelScope.launch {
        repository.updateTask(task)
        onUpdated()
    }

    fun toggleTaskCompleted(taskId: Long) = viewModelScope.launch {
        repository.toggleTaskCompleted(taskId)
    }

    fun toggleTaskPinned(taskId: Long) = viewModelScope.launch {
        repository.toggleTaskPinned(taskId)
    }

    fun deleteTask(taskId: Long) = viewModelScope.launch {
        repository.deleteTask(taskId)
        emitMessage("Task deleted")
    }

    fun saveReminder(
        taskId: Long,
        offsetLabel: String,
        triggerAtMillis: Long,
        repeatRule: String,
        notificationsEnabled: Boolean,
        onSaved: () -> Unit = {}
    ) = viewModelScope.launch {
        repository.saveReminder(taskId, offsetLabel, triggerAtMillis, repeatRule, notificationsEnabled)
        onSaved()
    }

    // --- Calendar & ScheduleSense ---
    fun addEvent(event: EventEntity, onDone: (List<ScheduleConflict>) -> Unit = {}) = viewModelScope.launch {
        val conflicts = repository.addEvent(event)
        onDone(conflicts)
    }

    fun rescheduleEvent(eventId: Long, newStartMillis: Long, newEndMillis: Long) = viewModelScope.launch {
        repository.rescheduleEvent(eventId, newStartMillis, newEndMillis)
        emitMessage("Event rescheduled")
    }

    fun deleteEvent(event: EventEntity) = viewModelScope.launch {
        repository.deleteEvent(event)
        emitMessage("Event removed")
    }

    // --- GroupMind & Revised Notice ---
    fun recomputeGroups() = viewModelScope.launch {
        repository.recomputeGroupsAndRevisions()
        emitMessage("Smart groups updated")
    }

    fun renameGroup(groupId: Long, newName: String) = viewModelScope.launch {
        repository.renameGroup(groupId, newName)
        emitMessage("Group renamed")
    }

    fun mergeGroups(sourceId: Long, targetId: Long) = viewModelScope.launch {
        repository.mergeGroups(sourceId, targetId)
        emitMessage("Groups merged")
    }

    fun resolveRevision(revisionId: Long, action: String, onDone: () -> Unit = {}) = viewModelScope.launch {
        repository.resolveRevision(revisionId, action)
        onDone()
    }

    // --- Search ---
    fun performSearch(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repository.smartSearch(query)
        }
    }

    // --- Notifications & Favourites ---
    fun markAllNotificationsRead() = viewModelScope.launch {
        repository.markAllNotificationsRead()
    }

    fun markNotificationRead(id: Long) = viewModelScope.launch {
        repository.markNotificationRead(id)
    }

    fun deleteNotification(id: Long) = viewModelScope.launch {
        repository.deleteNotification(id)
    }

    fun removeFavourite(fav: FavouriteEntity) = viewModelScope.launch {
        repository.removeFavourite(fav)
        emitMessage("Removed from favourites")
    }

    // --- ContextGuard Privacy Actions ---
    fun clearExtractedTextOnly() = viewModelScope.launch {
        repository.clearExtractedTextOnly()
        emitMessage("Extracted text cleared. Original photos preserved.")
    }

    fun deleteAnalysisHistory() = viewModelScope.launch {
        repository.deleteAnalysisHistoryPreservingPhotos()
        emitMessage("Analysis history deleted. Original photos preserved.")
    }

    fun getAnalysisStorageBytes(): Long = repository.getAnalysisStorageBytes()

    // --- Optional Demo Mode ---
    fun loadDemoDataset() = viewModelScope.launch {
        _isLoadingDemo.value = true
        repository.loadDemoDataset()
        _isLoadingDemo.value = false
        emitMessage("Sample demo data loaded & analysed with ML Kit")
    }

    fun clearDemoData() = viewModelScope.launch {
        repository.clearDemoData()
        emitMessage("Demo sample data removed")
    }

    // --- Opt-in Secure Backend ---
    fun setBackendEnabled(enabled: Boolean) = viewModelScope.launch { repository.setBackendEnabled(enabled) }
    fun setBackendUrl(url: String) = viewModelScope.launch { repository.setBackendUrl(url) }
    fun setCloudAiConsent(granted: Boolean) = viewModelScope.launch { repository.setCloudAiConsent(granted) }

    fun testBackendConnection(url: String) = viewModelScope.launch {
        _isSyncingBackend.value = true
        repository.checkBackendHealth(url).onSuccess { health ->
            val gemini = if (health.geminiConfigured) "Gemini ready" else "Local NLP fallback"
            val msg = "Connected (v${health.version}, $gemini)"
            _backendStatusText.value = msg
            emitMessage(msg)
        }.onFailure { err ->
            val msg = "Connection failed: ${err.message ?: "unreachable"}"
            _backendStatusText.value = msg
            emitMessage(msg)
        }
        _isSyncingBackend.value = false
    }

    fun connectBackendDevice(url: String) = viewModelScope.launch {
        _isSyncingBackend.value = true
        repository.connectBackendDevice(url).onSuccess {
            _backendStatusText.value = "Device connected (signed token saved)"
            emitMessage("Backend connected securely")
        }.onFailure { err ->
            _backendStatusText.value = "Connect failed: ${err.message ?: "error"}"
            emitMessage(_backendStatusText.value ?: "Connect failed")
        }
        _isSyncingBackend.value = false
    }

    fun syncWithBackend() = viewModelScope.launch {
        _isSyncingBackend.value = true
        repository.syncWithBackend().onSuccess { msg ->
            _backendStatusText.value = msg
            emitMessage(msg)
        }.onFailure { err ->
            _backendStatusText.value = err.message ?: "Sync failed"
            emitMessage(_backendStatusText.value ?: "Sync failed")
        }
        _isSyncingBackend.value = false
    }

    fun enhanceWithBackendAi(mediaId: Long) = viewModelScope.launch {
        _isSyncingBackend.value = true
        repository.enhanceAnalysisWithBackend(mediaId).onSuccess { msg ->
            emitMessage(msg)
        }.onFailure { err ->
            emitMessage(err.message ?: "Backend AI failed")
        }
        _isSyncingBackend.value = false
    }
}
