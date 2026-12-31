package com.gallerymind.ai.ui.navigation

import com.gallerymind.ai.ui.components.BottomTab

object Routes {
    // Group 1: Onboarding and Setup (01-06)
    const val SPLASH = "splash"                         // 01
    const val ONBOARD_GALLERY = "onboard_gallery"       // 02
    const val ONBOARD_ANALYSIS = "onboard_analysis"     // 03
    const val ONBOARD_REMINDERS = "onboard_reminders"   // 04
    const val WELCOME = "welcome"                       // 05
    const val PERMISSIONS = "permissions"               // 06

    // Group 2: Dashboard and Gallery (07-11)
    const val HOME = "home"                             // 07
    const val GALLERY = "gallery"                       // 08
    const val ALBUMS = "albums"                         // 09
    const val SCREENSHOTS = "screenshots"               // 10
    const val PHOTO_VIEWER = "photo_viewer/{mediaId}"   // 11

    // Group 3: AI Image Analysis (12-15)
    const val AI_SCAN = "ai_scan"                       // 12
    const val SCANNING = "scanning/{mediaId}"           // 13
    const val SNAP_ACTION = "snap_action/{mediaId}"     // 14
    const val EXTRACTED_TEXT = "extracted_text/{mediaId}" // 15

    // Group 4: Tasks and Reminders (16-21)
    const val NEW_TASK = "new_task?taskId={taskId}&mediaId={mediaId}" // 16
    const val MY_TASKS = "my_tasks"                     // 17
    const val TASK_DETAILS = "task_details/{taskId}"    // 18
    const val DEADLINE_GUARD = "deadline_guard"         // 19
    const val SET_REMINDER = "set_reminder/{taskId}"    // 20
    const val CALENDAR = "calendar"                     // 21

    // Group 5: Intelligent AI Features (22-26)
    const val SCHEDULE_SENSE = "schedule_sense"         // 22
    const val GROUP_MIND = "group_mind"                 // 23
    const val REVISED_NOTICE = "revised_notice?revisionId={revisionId}" // 24
    const val CONTEXT_GUARD = "context_guard"           // 25
    const val SMART_SEARCH = "smart_search"             // 26

    // Group 6: Notifications and Settings (27-30)
    const val NOTIFICATIONS = "notifications"           // 27
    const val FAVOURITES = "favourites"                 // 28
    const val PROFILE = "profile"                       // 29
    const val SETTINGS = "settings"                     // 30

    fun photoViewer(mediaId: Long) = "photo_viewer/$mediaId"
    fun scanning(mediaId: Long) = "scanning/$mediaId"
    fun snapAction(mediaId: Long) = "snap_action/$mediaId"
    fun extractedText(mediaId: Long) = "extracted_text/$mediaId"
    fun newTask(taskId: Long = -1L, mediaId: Long = -1L) = "new_task?taskId=$taskId&mediaId=$mediaId"
    fun taskDetails(taskId: Long) = "task_details/$taskId"
    fun setReminder(taskId: Long) = "set_reminder/$taskId"
    fun revisedNotice(revisionId: Long = -1L) = "revised_notice?revisionId=$revisionId"

    fun shouldShowBottomBar(route: String?): Boolean {
        if (route == null) return false
        val base = route.substringBefore("?").substringBefore("/")
        return base !in setOf(
            SPLASH, ONBOARD_GALLERY, ONBOARD_ANALYSIS, ONBOARD_REMINDERS,
            WELCOME, PERMISSIONS, "photo_viewer", "scanning"
        )
    }

    fun selectedTabForRoute(route: String?): BottomTab {
        val base = route?.substringBefore("?")?.substringBefore("/") ?: return BottomTab.HOME
        return when (base) {
            HOME -> BottomTab.HOME
            GALLERY, ALBUMS, SCREENSHOTS, FAVOURITES, "photo_viewer" -> BottomTab.GALLERY
            AI_SCAN, "scanning", "snap_action", "extracted_text" -> BottomTab.SCAN
            MY_TASKS, "new_task", "task_details", DEADLINE_GUARD, "set_reminder", CALENDAR, SCHEDULE_SENSE -> BottomTab.TASKS
            else -> BottomTab.PROFILE
        }
    }
}
