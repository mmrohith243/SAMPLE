package com.gallerymind.ai.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.BuildConfig
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.preferences.UserSettings
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.ButtonVisualState
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.ThemeMode

/**
 * SCREEN 30 — SETTINGS (All toggles persist to DataStore and control live behaviour)
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    mediaStorageBytes: Long,
    analysisStorageBytes: Long,
    isLoadingDemo: Boolean,
    isSyncingBackend: Boolean = false,
    backendStatusText: String? = null,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetImageAnalysis: (Boolean) -> Unit,
    onSetTaskSuggestions: (Boolean) -> Unit,
    onSetDeadlineDetection: (Boolean) -> Unit,
    onSetDuplicateDetection: (Boolean) -> Unit,
    onSetTaskReminders: (Boolean) -> Unit,
    onSetDeadlineAlerts: (Boolean) -> Unit,
    onSetConflictAlerts: (Boolean) -> Unit,
    onSetHideSensitive: (Boolean) -> Unit,
    onClearAnalysisHistory: () -> Unit,
    onSetBackendEnabled: (Boolean) -> Unit = {},
    onSetCloudAiConsent: (Boolean) -> Unit = {},
    onTestBackend: (String) -> Unit = {},
    onConnectBackend: (String) -> Unit = {},
    onSyncBackend: () -> Unit = {},
    onLoadDemoMode: () -> Unit,
    onClearDemoMode: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var backendUrlInput by remember(settings.backendUrl) { mutableStateOf(settings.backendUrl) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showDemoConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Settings",
            onBack = onBack,
            trailingIcon = GmIcons.Shield,
            onTrailingClick = onOpenPrivacy
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = GalleryMindTokens.ScreenHorizontalPadding,
                end = GalleryMindTokens.ScreenHorizontalPadding,
                top = 8.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeader(title = "Appearance")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { mode ->
                        GmFilterChip(
                            text = mode.label,
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { SectionHeader(title = "AI preferences") }
            item {
                ActionRow(title = "Image analysis", icon = GmIcons.Scan, toggleChecked = settings.imageAnalysisEnabled, onToggleChange = onSetImageAnalysis)
            }
            item {
                ActionRow(title = "Task suggestions", icon = GmIcons.Scan, toggleChecked = settings.taskSuggestionsEnabled, onToggleChange = onSetTaskSuggestions)
            }
            item {
                ActionRow(title = "Deadline detection", icon = GmIcons.Scan, toggleChecked = settings.deadlineDetectionEnabled, onToggleChange = onSetDeadlineDetection)
            }
            item {
                ActionRow(title = "Duplicate detection", icon = GmIcons.Scan, toggleChecked = settings.duplicateDetectionEnabled, onToggleChange = onSetDuplicateDetection)
            }
            item {
                Text(
                    "All OCR and AI processing runs on-device offline. Optional Gemini cloud enhancement requires a secure backend and explicit user consent.",
                    style = GmType.Caption,
                    color = colors.caption
                )
            }

            item { SectionHeader(title = "Notifications") }
            item {
                ActionRow(title = "Task reminders", icon = GmIcons.Bell, toggleChecked = settings.taskRemindersEnabled, onToggleChange = onSetTaskReminders)
            }
            item {
                ActionRow(title = "Deadline alerts", icon = GmIcons.Bell, toggleChecked = settings.deadlineAlertsEnabled, onToggleChange = onSetDeadlineAlerts)
            }
            item {
                ActionRow(title = "Schedule conflict alerts", icon = GmIcons.Bell, toggleChecked = settings.conflictAlertsEnabled, onToggleChange = onSetConflictAlerts)
            }

            item { SectionHeader(title = "Privacy") }
            item {
                ActionRow(title = "Photo permissions", subtitle = "ContextGuard AI", icon = GmIcons.Shield, onClick = onOpenPrivacy)
            }
            item {
                ActionRow(title = "Hide sensitive previews", icon = GmIcons.Shield, toggleChecked = settings.hideSensitivePreviews, onToggleChange = onSetHideSensitive)
            }
            item {
                ActionRow(title = "Clear analysis history", icon = GmIcons.Time, iconTint = colors.danger, onClick = { showClearConfirm = true })
            }

            item { SectionHeader(title = "General") }
            item {
                ActionRow(title = "Storage management", icon = GmIcons.Gallery, onClick = { showStorageDialog = true })
            }
            item {
                ActionRow(title = "Help and support", icon = GmIcons.Profile, onClick = { showHelpDialog = true })
            }
            item {
                ActionRow(title = "About GalleryMind AI", subtitle = "Version ${BuildConfig.VERSION_NAME}", icon = GmIcons.Logo, onClick = { showAboutDialog = true })
            }

            item { SectionHeader(title = "Cloud Sync & Optional AI Backend") }
            item {
                ActionRow(
                    title = "Enable optional backend",
                    subtitle = if (settings.backendToken.isNotBlank()) "Connected to ${settings.backendUrl}" else "Disabled by default (100% offline)",
                    icon = GmIcons.Shield,
                    toggleChecked = settings.backendEnabled,
                    onToggleChange = onSetBackendEnabled
                )
            }
            item {
                CustomTextField(
                    label = "Self-hosted backend URL",
                    value = backendUrlInput,
                    onValueChange = { backendUrlInput = it },
                    placeholder = "http://10.0.2.2:8080"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SecondaryButton(
                        text = if (isSyncingBackend) "Working..." else "Test",
                        state = if (isSyncingBackend) ButtonVisualState.LOADING else ButtonVisualState.DEFAULT,
                        onClick = { onTestBackend(backendUrlInput) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = if (settings.backendToken.isNotBlank()) "Reconnect" else "Connect",
                        onClick = { onConnectBackend(backendUrlInput) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (settings.backendEnabled && settings.backendToken.isNotBlank()) {
                item {
                    SecondaryButton(
                        text = if (isSyncingBackend) "Syncing..." else "Sync tasks & events now",
                        state = if (isSyncingBackend) ButtonVisualState.LOADING else ButtonVisualState.DEFAULT,
                        onClick = onSyncBackend
                    )
                }
            }
            item {
                ActionRow(
                    title = "Allow redacted OCR for AI",
                    subtitle = "Explicit consent before sending text to backend",
                    icon = GmIcons.Scan,
                    toggleChecked = settings.cloudAiConsent,
                    onToggleChange = onSetCloudAiConsent
                )
            }
            if (!backendStatusText.isNullOrBlank()) {
                item {
                    Text(backendStatusText, style = GmType.Caption, color = colors.primaryBlue)
                }
            }

            item { SectionHeader(title = "Demo mode (Optional)") }
            item {
                Text(
                    "Off by default. Load real rendered sample notice PNGs so you can evaluate ML Kit OCR, revised deadline detection, and schedule conflicts without using personal photos.",
                    style = GmType.Caption,
                    color = colors.caption
                )
                Spacer(Modifier.height(8.dp))
                if (settings.demoModeLoaded) {
                    SecondaryButton(
                        text = "Clear demo sample data",
                        textColor = colors.danger,
                        containerColor = colors.alertRedBg,
                        onClick = onClearDemoMode
                    )
                } else {
                    SecondaryButton(
                        text = if (isLoadingDemo) "Loading & scanning samples..." else "Load demo sample data",
                        state = if (isLoadingDemo) ButtonVisualState.LOADING else ButtonVisualState.DEFAULT,
                        onClick = { showDemoConfirm = true }
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmationDialog(
            title = "Clear local data?",
            message = "Analysis history, smart groups, and revision detections will be cleared. Original photos will stay on this device.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                onClearAnalysisHistory()
            },
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showStorageDialog) {
        InfoOverlayDialog(
            title = "Device storage",
            message = "${DateTimeUtils.formatFileSize(mediaStorageBytes)} indexed media\n${DateTimeUtils.formatFileSize(analysisStorageBytes)} local analysis database & capture cache",
            primaryText = "Open Privacy",
            secondaryText = "Close",
            onPrimary = {
                showStorageDialog = false
                onOpenPrivacy()
            },
            onDismiss = { showStorageDialog = false }
        )
    }

    if (showHelpDialog) {
        InfoOverlayDialog(
            title = "How to scan",
            message = "Pick a screenshot from Gallery, Photo Picker, or Camera, tap Analyse image, and review the suggested title, category, and deadline before saving it as a task.",
            primaryText = "Got it",
            secondaryText = null,
            onPrimary = { showHelpDialog = false },
            onDismiss = { showHelpDialog = false }
        )
    }

    if (showAboutDialog) {
        InfoOverlayDialog(
            title = "GalleryMind AI",
            message = "Version ${BuildConfig.VERSION_NAME}\nFrom Screenshots to Smart Actions.\n\n100% offline-first using Google ML Kit OCR, Room FTS4, WorkManager, AlarmManager, TF-IDF GroupMind AI, ContextGuard AI, DeadlineGuard AI, and ScheduleSense AI.",
            primaryText = "Close",
            secondaryText = null,
            onPrimary = { showAboutDialog = false },
            onDismiss = { showAboutDialog = false }
        )
    }

    if (showDemoConfirm) {
        ConfirmationDialog(
            title = "Load demo sample data?",
            message = "This creates explicitly labelled sample photos, notice PNGs processed through real ML Kit OCR, and two overlapping calendar events. You can remove them anytime.",
            confirmText = "Load demo",
            onConfirm = {
                showDemoConfirm = false
                onLoadDemoMode()
            },
            onDismiss = { showDemoConfirm = false }
        )
    }
}
