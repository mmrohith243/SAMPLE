package com.gallerymind.ai.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gallerymind.ai.ui.GalleryMindViewModel
import com.gallerymind.ai.ui.calendar.CalendarScreen
import com.gallerymind.ai.ui.calendar.ScheduleSenseScreen
import com.gallerymind.ai.ui.components.BottomTab
import com.gallerymind.ai.ui.components.CustomBottomNavigation
import com.gallerymind.ai.ui.components.ScanFloatingButton
import com.gallerymind.ai.ui.favourites.FavouritesScreen
import com.gallerymind.ai.ui.gallery.AlbumsScreen
import com.gallerymind.ai.ui.gallery.PhotoViewerScreen
import com.gallerymind.ai.ui.gallery.ScreenshotsScreen
import com.gallerymind.ai.ui.gallery.SmartGalleryScreen
import com.gallerymind.ai.ui.groups.ContextGuardScreen
import com.gallerymind.ai.ui.groups.GroupMindScreen
import com.gallerymind.ai.ui.groups.RevisedNoticeScreen
import com.gallerymind.ai.ui.home.HomeDashboardScreen
import com.gallerymind.ai.ui.notifications.NotificationsScreen
import com.gallerymind.ai.ui.onboarding.OnboardingPagerScreen
import com.gallerymind.ai.ui.onboarding.PermissionsScreen
import com.gallerymind.ai.ui.onboarding.SplashScreen
import com.gallerymind.ai.ui.onboarding.WelcomeScreen
import com.gallerymind.ai.ui.profile.ProfileScreen
import com.gallerymind.ai.ui.scanner.AiScanScreen
import com.gallerymind.ai.ui.scanner.AiScanningScreen
import com.gallerymind.ai.ui.scanner.ExtractedTextScreen
import com.gallerymind.ai.ui.scanner.SnapActionResultScreen
import com.gallerymind.ai.ui.search.SmartSearchScreen
import com.gallerymind.ai.ui.settings.SettingsScreen
import com.gallerymind.ai.ui.tasks.DeadlineGuardScreen
import com.gallerymind.ai.ui.tasks.MyTasksScreen
import com.gallerymind.ai.ui.tasks.NewTaskScreen
import com.gallerymind.ai.ui.tasks.SetReminderScreen
import com.gallerymind.ai.ui.tasks.TaskDetailsScreen
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons

@Composable
fun GalleryMindAppRoot(
    viewModel: GalleryMindViewModel,
    initialDeepLinkRoute: String? = null,
    initialDeepLinkId: Long = -1L,
    onDeepLinkHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = GalleryMindTokens.colors

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val screenshots by viewModel.screenshots.collectAsStateWithLifecycle()
    val deletedMedia by viewModel.deletedMedia.collectAsStateWithLifecycle()
    val photoCount by viewModel.photoCount.collectAsStateWithLifecycle()
    val screenshotCount by viewModel.screenshotCount.collectAsStateWithLifecycle()
    val totalMediaSizeBytes by viewModel.totalMediaSizeBytes.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val albumCrossRefs by viewModel.albumCrossRefs.collectAsStateWithLifecycle()
    val analysedMap by viewModel.analysedMap.collectAsStateWithLifecycle()
    val analysedCount by viewModel.analysedCount.collectAsStateWithLifecycle()
    val activeSuggestionCount by viewModel.activeSuggestionCount.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val evaluatedTasks by viewModel.evaluatedTasks.collectAsStateWithLifecycle()
    val taskStats by viewModel.taskStats.collectAsStateWithLifecycle()
    val activeReminders by viewModel.activeReminders.collectAsStateWithLifecycle()
    val activeReminderCount by viewModel.activeReminderCount.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val scheduleConflicts by viewModel.scheduleConflicts.collectAsStateWithLifecycle()
    val smartGroups by viewModel.smartGroups.collectAsStateWithLifecycle()
    val groupCrossRefs by viewModel.groupCrossRefs.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val savedTexts by viewModel.savedTexts.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val revisions by viewModel.revisions.collectAsStateWithLifecycle()
    val pendingRevisions by viewModel.pendingRevisions.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val activeAlbumFilter by viewModel.selectedAlbumFilter.collectAsStateWithLifecycle()
    val selectedScanMediaId by viewModel.selectedScanMediaId.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val batchScanState by viewModel.batchScanState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncingGallery.collectAsStateWithLifecycle()
    val isLoadingDemo by viewModel.isLoadingDemo.collectAsStateWithLifecycle()
    val isSyncingBackend by viewModel.isSyncingBackend.collectAsStateWithLifecycle()
    val backendStatusText by viewModel.backendStatusText.collectAsStateWithLifecycle()
    val pendingSharedMediaId by viewModel.pendingSharedMediaId.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = Routes.shouldShowBottomBar(currentRoute)
    val selectedTab = Routes.selectedTabForRoute(currentRoute)

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle Android Share Sheet image -> go straight to AI Scan
    LaunchedEffect(pendingSharedMediaId) {
        val mid = pendingSharedMediaId ?: return@LaunchedEffect
        viewModel.consumePendingSharedMedia()
        navController.navigate(Routes.scanning(mid))
        viewModel.startScan(mid) { doneId ->
            navController.navigate(Routes.snapAction(doneId)) {
                popUpTo(Routes.SCANNING) { inclusive = true }
            }
        }
    }

    // Handle notification click deep link after onboarding
    LaunchedEffect(initialDeepLinkRoute, settings.onboardingCompleted) {
        val target = initialDeepLinkRoute ?: return@LaunchedEffect
        if (!settings.onboardingCompleted) return@LaunchedEffect
        when (target) {
            "task_details" -> if (initialDeepLinkId > 0) navController.navigate(Routes.taskDetails(initialDeepLinkId))
            "snap_action" -> if (initialDeepLinkId > 0) navController.navigate(Routes.snapAction(initialDeepLinkId))
            "revised_notice" -> navController.navigate(Routes.revisedNotice(initialDeepLinkId))
            "schedule_sense" -> navController.navigate(Routes.SCHEDULE_SENSE)
            "tasks" -> navController.navigate(Routes.MY_TASKS)
        }
        onDeepLinkHandled()
    }

    fun navigateTopLevel(tab: BottomTab) {
        val dest = when (tab) {
            BottomTab.HOME -> Routes.HOME
            BottomTab.GALLERY -> Routes.GALLERY
            BottomTab.SCAN -> Routes.AI_SCAN
            BottomTab.TASKS -> Routes.MY_TASKS
            BottomTab.PROFILE -> Routes.PROFILE
        }
        navController.navigate(dest) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val fabRouteBase = currentRoute?.substringBefore("?")?.substringBefore("/")
    Scaffold(
        containerColor = if (fabRouteBase == "photo_viewer") colors.viewerBg else colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        bottomBar = {
            if (showBottomBar) {
                CustomBottomNavigation(
                    selectedTab = selectedTab,
                    onSelectTab = ::navigateTopLevel
                )
            }
        },
        floatingActionButton = {
            when (fabRouteBase) {
                Routes.GALLERY -> ScanFloatingButton(
                    icon = GmIcons.Scan,
                    contentDescription = "Scan image with AI",
                    onClick = { navController.navigate(Routes.AI_SCAN) }
                )
                Routes.MY_TASKS -> ScanFloatingButton(
                    icon = GmIcons.Add,
                    contentDescription = "Create new task",
                    onClick = { navController.navigate(Routes.newTask()) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = {
                    fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 16 }
                },
                exitTransition = {
                    fadeOut(tween(220))
                },
                popEnterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 18 }
                },
                popExitTransition = {
                    fadeOut(tween(220)) + slideOutHorizontally(tween(220)) { it / 16 }
                }
            ) {
                // 01 — Splash
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onboardingCompleted = settings.onboardingCompleted,
                        onNavigateNext = { goHome ->
                            val target = if (goHome) Routes.HOME else Routes.ONBOARD_GALLERY
                            navController.navigate(target) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                // 02, 03, 04 — Onboarding Pager
                composable(Routes.ONBOARD_GALLERY) {
                    OnboardingPagerScreen(
                        initialPage = 0,
                        onSkip = { navController.navigate(Routes.WELCOME) },
                        onFinish = { navController.navigate(Routes.WELCOME) }
                    )
                }
                composable(Routes.ONBOARD_ANALYSIS) {
                    OnboardingPagerScreen(
                        initialPage = 1,
                        onSkip = { navController.navigate(Routes.WELCOME) },
                        onFinish = { navController.navigate(Routes.WELCOME) }
                    )
                }
                composable(Routes.ONBOARD_REMINDERS) {
                    OnboardingPagerScreen(
                        initialPage = 2,
                        onSkip = { navController.navigate(Routes.WELCOME) },
                        onFinish = { navController.navigate(Routes.WELCOME) }
                    )
                }

                // 05 — Welcome & Personalisation
                composable(Routes.WELCOME) {
                    WelcomeScreen(
                        initialName = profile?.displayName ?: settings.displayName,
                        initialRole = profile?.role ?: settings.role,
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onContinue = { name, role ->
                            viewModel.saveProfile(name, role)
                            navController.navigate(Routes.PERMISSIONS)
                        },
                        onSkipPersonalisation = {
                            navController.navigate(Routes.PERMISSIONS)
                        }
                    )
                }

                // 06 — Permissions
                composable(Routes.PERMISSIONS) {
                    PermissionsScreen(
                        onBack = { navController.popBackStack() },
                        onContinue = {
                            viewModel.completeOnboarding()
                            viewModel.syncGallery()
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                        onOpenPrivacyControls = { navController.navigate(Routes.CONTEXT_GUARD) },
                        onMediaPermissionGranted = { viewModel.syncGallery() }
                    )
                }

                // 07 — Home Dashboard
                composable(Routes.HOME) {
                    HomeDashboardScreen(
                        profile = profile,
                        displayNameFallback = settings.displayName,
                        unreadNotifications = unreadNotificationCount,
                        photoCount = photoCount,
                        screenshotCount = screenshotCount,
                        taskStats = taskStats,
                        activeSuggestionCount = activeSuggestionCount,
                        recentPhotos = allMedia.filter { !it.isScreenshot }.take(3),
                        recentScreenshots = screenshots.take(3),
                        analysedMap = analysedMap,
                        evaluatedTasks = evaluatedTasks,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onOpenProfile = { navigateTopLevel(BottomTab.PROFILE) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenSearch = { navController.navigate(Routes.SMART_SEARCH) },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onOpenGallery = {
                            viewModel.setAlbumFilter(null)
                            navigateTopLevel(BottomTab.GALLERY)
                        },
                        onOpenScreenshots = { navController.navigate(Routes.SCREENSHOTS) },
                        onOpenTasks = { navigateTopLevel(BottomTab.TASKS) },
                        onOpenDeadlines = { navController.navigate(Routes.DEADLINE_GUARD) },
                        onOpenGroups = { navController.navigate(Routes.GROUP_MIND) },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onOpenFavourites = { navController.navigate(Routes.FAVOURITES) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onOpenTask = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onToggleTaskComplete = { id -> viewModel.toggleTaskCompleted(id) }
                    )
                }

                // 08 — Smart Gallery
                composable(Routes.GALLERY) {
                    SmartGalleryScreen(
                        allMedia = allMedia,
                        deletedMedia = deletedMedia,
                        analysedMap = analysedMap,
                        activeAlbumFilter = activeAlbumFilter,
                        albumCrossRefs = albumCrossRefs,
                        albums = albums,
                        isSyncing = isSyncing,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onClearAlbumFilter = { viewModel.setAlbumFilter(null) },
                        onBack = { navigateTopLevel(BottomTab.HOME) },
                        onOpenSearch = { navController.navigate(Routes.SMART_SEARCH) },
                        onOpenAlbums = { navController.navigate(Routes.ALBUMS) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onPickImages = { uris -> viewModel.importPickedUris(uris) },
                        onRefreshGallery = { viewModel.syncGallery() },
                        onBatchAnalyze = { ids -> viewModel.batchAnalyze(ids) },
                        onAddToAlbum = { albumId, ids -> viewModel.addMediaToAlbum(albumId, ids) },
                        onRestoreDeleted = { id -> viewModel.restoreMedia(id) }
                    )
                }

                // 09 — Albums
                composable(Routes.ALBUMS) {
                    AlbumsScreen(
                        albums = albums,
                        albumCrossRefs = albumCrossRefs,
                        allMedia = allMedia,
                        deletedMedia = deletedMedia,
                        analysedMap = analysedMap,
                        onBack = { navController.popBackStack() },
                        onOpenPhotosTab = {
                            viewModel.setAlbumFilter(null)
                            navController.popBackStack()
                        },
                        onOpenAlbum = { albumName ->
                            when (albumName) {
                                "Screenshots" -> navController.navigate(Routes.SCREENSHOTS)
                                "Favourites" -> navController.navigate(Routes.FAVOURITES)
                                "AI Organised" -> navController.navigate(Routes.GROUP_MIND)
                                else -> {
                                    viewModel.setAlbumFilter(albumName)
                                    navController.navigate(Routes.GALLERY) { launchSingleTop = true }
                                }
                            }
                        },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onCreateAlbum = { name -> viewModel.createAlbum(name) },
                        onRenameAlbum = { id, newName -> viewModel.renameAlbum(id, newName) }
                    )
                }

                // 10 — Screenshots
                composable(Routes.SCREENSHOTS) {
                    ScreenshotsScreen(
                        screenshots = screenshots,
                        analysedMap = analysedMap,
                        batchState = batchScanState,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onOpenSearch = { navController.navigate(Routes.SMART_SEARCH) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onBatchAnalyze = { viewModel.batchAnalyze(null) },
                        onPickScreenshots = { uris -> viewModel.importPickedUris(uris) }
                    )
                }

                // 11 — Photo Viewer
                composable(
                    route = Routes.PHOTO_VIEWER,
                    arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
                ) { entry ->
                    val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                    PhotoViewerScreen(
                        mediaId = mediaId,
                        allMedia = allMedia,
                        onBack = { navController.popBackStack() },
                        onToggleFavourite = { viewModel.toggleMediaFavourite(it) },
                        onDelete = { viewModel.softDeleteMedia(it) },
                        onAnalyseWithAi = { id ->
                            viewModel.selectMediaForScan(id)
                            navController.navigate(Routes.scanning(id))
                            viewModel.startScan(id) { doneId ->
                                navController.navigate(Routes.snapAction(doneId)) {
                                    popUpTo(Routes.SCANNING) { inclusive = true }
                                }
                            }
                        },
                        onExtractText = { id -> navController.navigate(Routes.extractedText(id)) },
                        onCreateTask = { id -> navController.navigate(Routes.newTask(mediaId = id)) }
                    )
                }

                // 12 — AI Scan
                composable(Routes.AI_SCAN) {
                    AiScanScreen(
                        allMedia = allMedia,
                        screenshots = screenshots,
                        selectedMediaId = selectedScanMediaId,
                        onBack = { navController.popBackStack() },
                        onSelectMedia = { viewModel.selectMediaForScan(it) },
                        onOpenGallery = { navController.navigate(Routes.GALLERY) },
                        onOpenScreenshots = { navController.navigate(Routes.SCREENSHOTS) },
                        onPickImage = { uri -> viewModel.importPickedUris(listOf(uri)) },
                        onCreateCaptureOutput = { viewModel.createCaptureOutput() },
                        onRegisterCapture = { uri, cb -> viewModel.registerCapturedImage(uri, cb) },
                        onStartScan = { id ->
                            navController.navigate(Routes.scanning(id))
                            viewModel.startScan(id) { doneId ->
                                navController.navigate(Routes.snapAction(doneId)) {
                                    popUpTo(Routes.SCANNING) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                // 13 — Scanning
                composable(
                    route = Routes.SCANNING,
                    arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
                ) { entry ->
                    val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                    val media = allMedia.firstOrNull { it.id == mediaId }
                    AiScanningScreen(
                        media = media,
                        scanState = scanState,
                        onRetry = {
                            viewModel.startScan(mediaId) { doneId ->
                                navController.navigate(Routes.snapAction(doneId)) {
                                    popUpTo(Routes.SCANNING) { inclusive = true }
                                }
                            }
                        },
                        onCancel = {
                            viewModel.cancelScan()
                            navController.popBackStack()
                        }
                    )
                }

                // 14 — SnapAction AI Results
                composable(
                    route = Routes.SNAP_ACTION,
                    arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
                ) { entry ->
                    val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                    val media = allMedia.firstOrNull { it.id == mediaId }
                    val analysis = analysedMap[mediaId]
                    SnapActionResultScreen(
                        media = media,
                        analysis = analysis,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        backendEnhanceAvailable = settings.backendEnabled && settings.cloudAiConsent && settings.backendToken.isNotBlank(),
                        isEnhancingBackend = isSyncingBackend,
                        onBack = { navController.popBackStack() },
                        onCreateTask = { id -> navController.navigate(Routes.newTask(mediaId = id)) },
                        onSetReminder = { id ->
                            // Create task form or open reminder for linked task
                            val linkedTask = tasks.firstOrNull { it.sourceMediaId == id }
                            if (linkedTask != null) navController.navigate(Routes.setReminder(linkedTask.id))
                            else navController.navigate(Routes.newTask(mediaId = id))
                        },
                        onViewExtractedText = { id -> navController.navigate(Routes.extractedText(id)) },
                        onDismissSuggestion = { id ->
                            viewModel.dismissSuggestion(id)
                            navigateTopLevel(BottomTab.HOME)
                        },
                        onRescan = { id ->
                            navController.navigate(Routes.scanning(id))
                            viewModel.startScan(id) { doneId ->
                                navController.navigate(Routes.snapAction(doneId)) {
                                    popUpTo(Routes.SCANNING) { inclusive = true }
                                }
                            }
                        },
                        onEnhanceWithBackend = { id -> viewModel.enhanceWithBackendAi(id) }
                    )
                }

                // 15 — Extracted Text
                composable(
                    route = Routes.EXTRACTED_TEXT,
                    arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
                ) { entry ->
                    val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                    val media = allMedia.firstOrNull { it.id == mediaId }
                    val analysis = analysedMap[mediaId]
                    ExtractedTextScreen(
                        media = media,
                        analysis = analysis,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onSaveEditedText = { id, text -> viewModel.updateAnalysisText(id, text) },
                        onSaveToFavourites = { mid, uri, title, text, sensitive ->
                            viewModel.saveExtractedText(mid, uri, title, text, sensitive)
                        },
                        onCreateTask = { id -> navController.navigate(Routes.newTask(mediaId = id)) },
                        onMessage = { viewModel.emitMessage(it) }
                    )
                }

                // 16 — New / Edit Task
                composable(
                    route = Routes.NEW_TASK,
                    arguments = listOf(
                        navArgument("taskId") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("mediaId") { type = NavType.LongType; defaultValue = -1L },
                    )
                ) { entry ->
                    val taskId = entry.arguments?.getLong("taskId") ?: -1L
                    val mediaId = entry.arguments?.getLong("mediaId") ?: -1L
                    val existing = tasks.firstOrNull { it.id == taskId }
                    val srcMedia = allMedia.firstOrNull { it.id == mediaId }
                    val srcAnalysis = analysedMap[mediaId]
                    NewTaskScreen(
                        existingTask = existing,
                        sourceMedia = srcMedia,
                        sourceAnalysis = srcAnalysis,
                        onBack = { navController.popBackStack() },
                        onViewMyTasks = {
                            navController.navigate(Routes.MY_TASKS) {
                                popUpTo(Routes.NEW_TASK) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onSaveTask = { entity, onCreated ->
                            if (existing != null) {
                                viewModel.updateTask(entity) { onCreated(entity.id) }
                            } else {
                                viewModel.createTask(entity, onCreated)
                            }
                        },
                        onOpenReminderForTask = { id ->
                            navController.navigate(Routes.setReminder(id)) {
                                popUpTo(Routes.NEW_TASK) { inclusive = true }
                            }
                        },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) }
                    )
                }

                // 17 — My Tasks
                composable(Routes.MY_TASKS) {
                    MyTasksScreen(
                        stats = taskStats,
                        evaluatedTasks = evaluatedTasks,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navigateTopLevel(BottomTab.HOME) },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onOpenDeadlineGuard = { navController.navigate(Routes.DEADLINE_GUARD) },
                        onOpenTaskDetails = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onToggleComplete = { id -> viewModel.toggleTaskCompleted(id) }
                    )
                }

                // 18 — Task Details
                composable(
                    route = Routes.TASK_DETAILS,
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { entry ->
                    val taskId = entry.arguments?.getLong("taskId") ?: -1L
                    val task = tasks.firstOrNull { it.id == taskId }
                    val taskReminders = activeReminders.filter { it.taskId == taskId }
                    TaskDetailsScreen(
                        task = task,
                        reminders = taskReminders,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onToggleComplete = { id -> viewModel.toggleTaskCompleted(id) },
                        onEditTask = { id -> navController.navigate(Routes.newTask(taskId = id)) },
                        onDeleteTask = { id -> viewModel.deleteTask(id) },
                        onOpenReminder = { id -> navController.navigate(Routes.setReminder(id)) },
                        onOpenDeadlineGuard = { navController.navigate(Routes.DEADLINE_GUARD) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) }
                    )
                }

                // 19 — DeadlineGuard AI
                composable(Routes.DEADLINE_GUARD) {
                    DeadlineGuardScreen(
                        evaluatedTasks = evaluatedTasks,
                        onBack = { navController.popBackStack() },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onOpenTask = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onManageReminders = { taskId ->
                            if (taskId > 0) navController.navigate(Routes.setReminder(taskId))
                            else navController.navigate(Routes.newTask())
                        }
                    )
                }

                // 20 — Set Reminder
                composable(
                    route = Routes.SET_REMINDER,
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { entry ->
                    val taskId = entry.arguments?.getLong("taskId") ?: -1L
                    val task = tasks.firstOrNull { it.id == taskId }
                    SetReminderScreen(
                        task = task,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onSaveReminder = { tid, label, trigger, repeat, enabled, onSaved ->
                            viewModel.saveReminder(tid, label, trigger, repeat, enabled, onSaved)
                        },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) }
                    )
                }

                // 21 — Calendar
                composable(Routes.CALENDAR) {
                    CalendarScreen(
                        events = events,
                        tasks = tasks,
                        conflicts = scheduleConflicts,
                        onBack = { navController.popBackStack() },
                        onOpenAgenda = { navController.navigate(Routes.DEADLINE_GUARD) },
                        onOpenScheduleSense = { navController.navigate(Routes.SCHEDULE_SENSE) },
                        onOpenTask = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onToggleTaskComplete = { id -> viewModel.toggleTaskCompleted(id) },
                        onAddEvent = { ev, done -> viewModel.addEvent(ev, done) },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) }
                    )
                }

                // 22 — ScheduleSense AI
                composable(Routes.SCHEDULE_SENSE) {
                    ScheduleSenseScreen(
                        conflicts = scheduleConflicts,
                        scheduleSenseEngine = viewModel.scheduleSense,
                        onBack = { navController.popBackStack() },
                        onRescheduleEvent = { id, s, e -> viewModel.rescheduleEvent(id, s, e) },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) }
                    )
                }

                // 23 — GroupMind AI
                composable(Routes.GROUP_MIND) {
                    GroupMindScreen(
                        groups = smartGroups,
                        crossRefs = groupCrossRefs,
                        pendingRevisionCount = pendingRevisions.size,
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onRecomputeGroups = { viewModel.recomputeGroups() },
                        onRenameGroup = { id, name -> viewModel.renameGroup(id, name) },
                        onMergeGroups = { src, dst -> viewModel.mergeGroups(src, dst) },
                        onOpenRevisedNotices = { navController.navigate(Routes.revisedNotice()) },
                        onOpenScreenshots = { navController.navigate(Routes.SCREENSHOTS) }
                    )
                }

                // 24 — Revised Notice Detection
                composable(
                    route = Routes.REVISED_NOTICE,
                    arguments = listOf(navArgument("revisionId") { type = NavType.LongType; defaultValue = -1L })
                ) { entry ->
                    val revisionId = entry.arguments?.getLong("revisionId") ?: -1L
                    RevisedNoticeScreen(
                        revisionId = revisionId,
                        allRevisions = revisions,
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onResolveRevision = { id, action, done -> viewModel.resolveRevision(id, action, done) }
                    )
                }

                // 25 — ContextGuard AI
                composable(Routes.CONTEXT_GUARD) {
                    ContextGuardScreen(
                        analysedCount = analysedCount,
                        sensitiveCount = analysedMap.values.count { it.hasSensitiveInfo },
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                        onOpenScreenshots = { navController.navigate(Routes.SCREENSHOTS) },
                        onToggleHideSensitive = { viewModel.setHideSensitivePreviews(it) },
                        onClearExtractedText = { viewModel.clearExtractedTextOnly() },
                        onDeleteAnalysisHistory = { viewModel.deleteAnalysisHistory() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) }
                    )
                }

                // 26 — Smart Search
                composable(Routes.SMART_SEARCH) {
                    SmartSearchScreen(
                        query = searchQuery,
                        results = searchResults,
                        history = searchHistory,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onQueryChange = { viewModel.performSearch(it) },
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onOpenExtractedText = { id -> navController.navigate(Routes.extractedText(id)) },
                        onOpenTask = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onToggleTaskComplete = { id -> viewModel.toggleTaskCompleted(id) }
                    )
                }

                // 27 — Notifications
                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { navController.popBackStack() },
                        onMarkAllRead = { viewModel.markAllNotificationsRead() },
                        onDeleteNotification = { viewModel.deleteNotification(it) },
                        onOpenNotification = { item ->
                            viewModel.markNotificationRead(item.id)
                            when (item.targetRoute) {
                                "task_details" -> item.targetId?.let { navController.navigate(Routes.taskDetails(it)) } ?: navController.navigate(Routes.MY_TASKS)
                                "snap_action" -> item.targetId?.let { navController.navigate(Routes.snapAction(it)) } ?: navController.navigate(Routes.AI_SCAN)
                                "revised_notice" -> navController.navigate(Routes.revisedNotice(item.targetId ?: -1L))
                                "schedule_sense" -> navController.navigate(Routes.SCHEDULE_SENSE)
                                "deadline_guard" -> navController.navigate(Routes.DEADLINE_GUARD)
                                else -> navController.navigate(Routes.MY_TASKS)
                            }
                        },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }

                // 28 — Favourites
                composable(Routes.FAVOURITES) {
                    FavouritesScreen(
                        allMedia = allMedia,
                        pinnedTasks = tasks.filter { it.isPinned },
                        savedTexts = savedTexts,
                        favourites = favourites,
                        hideSensitivePreviews = settings.hideSensitivePreviews,
                        onBack = { navController.popBackStack() },
                        onOpenScan = { navController.navigate(Routes.AI_SCAN) },
                        onOpenPhoto = { id -> navController.navigate(Routes.photoViewer(id)) },
                        onOpenTask = { id -> navController.navigate(Routes.taskDetails(id)) },
                        onToggleTaskComplete = { id -> viewModel.toggleTaskCompleted(id) },
                        onRemoveFavourite = { fav -> viewModel.removeFavourite(fav) }
                    )
                }

                // 29 — Profile
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        profile = profile,
                        displayNameFallback = settings.displayName,
                        roleFallback = settings.role,
                        analysedCount = analysedCount,
                        completedTasksCount = taskStats.completed,
                        activeReminderCount = activeReminderCount,
                        mediaStorageBytes = totalMediaSizeBytes,
                        analysisStorageBytes = remember(analysedCount) { viewModel.getAnalysisStorageBytes() },
                        activityLogs = activityLogs,
                        onBack = { navigateTopLevel(BottomTab.HOME) },
                        onEditProfile = { navController.navigate(Routes.WELCOME) },
                        onUpdateAvatar = { n, r, uri -> viewModel.saveProfile(n, r, uri) },
                        onOpenPrivacy = { navController.navigate(Routes.CONTEXT_GUARD) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }

                // 30 — Settings
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        mediaStorageBytes = totalMediaSizeBytes,
                        analysisStorageBytes = remember(analysedCount) { viewModel.getAnalysisStorageBytes() },
                        isLoadingDemo = isLoadingDemo,
                        isSyncingBackend = isSyncingBackend,
                        backendStatusText = backendStatusText,
                        onBack = { navController.popBackStack() },
                        onOpenPrivacy = { navController.navigate(Routes.CONTEXT_GUARD) },
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetImageAnalysis = { viewModel.setImageAnalysis(it) },
                        onSetTaskSuggestions = { viewModel.setTaskSuggestions(it) },
                        onSetDeadlineDetection = { viewModel.setDeadlineDetection(it) },
                        onSetDuplicateDetection = { viewModel.setDuplicateDetection(it) },
                        onSetTaskReminders = { viewModel.setTaskReminders(it) },
                        onSetDeadlineAlerts = { viewModel.setDeadlineAlerts(it) },
                        onSetConflictAlerts = { viewModel.setConflictAlerts(it) },
                        onSetHideSensitive = { viewModel.setHideSensitivePreviews(it) },
                        onClearAnalysisHistory = { viewModel.deleteAnalysisHistory() },
                        onSetBackendEnabled = { viewModel.setBackendEnabled(it) },
                        onSetCloudAiConsent = { viewModel.setCloudAiConsent(it) },
                        onTestBackend = { viewModel.testBackendConnection(it) },
                        onConnectBackend = { viewModel.connectBackendDevice(it) },
                        onSyncBackend = { viewModel.syncWithBackend() },
                        onLoadDemoMode = { viewModel.loadDemoDataset() },
                        onClearDemoMode = { viewModel.clearDemoData() }
                    )
                }
            }
        }
    }
}
