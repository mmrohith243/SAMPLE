package com.gallerymind.ai.ui.favourites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.FavouriteEntity
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.SavedTextEntity
import com.gallerymind.ai.data.entity.TaskEntity
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GalleryMindSearchBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.components.TaskCard
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons

/**
 * SCREEN 28 — FAVOURITES
 */
@Composable
fun FavouritesScreen(
    allMedia: List<MediaItemEntity>,
    pinnedTasks: List<TaskEntity>,
    savedTexts: List<SavedTextEntity>,
    favourites: List<FavouriteEntity>,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskComplete: (Long) -> Unit,
    onRemoveFavourite: (FavouriteEntity) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var search by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf("Grid") } // Grid | List
    var filterType by remember { mutableStateOf("All") }
    var removeTarget by remember { mutableStateOf<FavouriteEntity?>(null) }

    val favPhotos = remember(allMedia, search) {
        allMedia.filter { it.isFavourite && !it.isScreenshot && (search.isBlank() || it.displayName.contains(search, true)) }
    }
    val favShots = remember(allMedia, search) {
        allMedia.filter { it.isFavourite && it.isScreenshot && (search.isBlank() || it.displayName.contains(search, true)) }
    }
    val filteredTexts = remember(savedTexts, search) {
        savedTexts.filter { search.isBlank() || it.title.contains(search, true) || it.content.contains(search, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "Favourites", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = GalleryMindTokens.ScreenHorizontalPadding,
                end = GalleryMindTokens.ScreenHorizontalPadding,
                top = 8.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GalleryMindSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search favourites & saved notes"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GmFilterChip(text = "Grid", selected = viewMode == "Grid", onClick = { viewMode = "Grid" }, modifier = Modifier.weight(1f))
                    GmFilterChip(text = "List", selected = viewMode == "List", onClick = { viewMode = "List" }, modifier = Modifier.weight(1f))
                    GmFilterChip(
                        text = if (filterType == "All") "Filter" else filterType,
                        selected = filterType != "All",
                        onClick = {
                            filterType = when (filterType) {
                                "All" -> "Photos"
                                "Photos" -> "Screenshots"
                                "Screenshots" -> "Notes"
                                else -> "All"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (favPhotos.isEmpty() && favShots.isEmpty() && pinnedTasks.isEmpty() && filteredTexts.isEmpty()) {
                item {
                    EmptyState(
                        title = "No saved items yet",
                        subtitle = "Tap the heart icon on any photo, pin a task, or save extracted OCR text to find it here.",
                        icon = GmIcons.Heart
                    )
                }
            }

            if ((filterType == "All" || filterType == "Photos") && favPhotos.isNotEmpty()) {
                item { SectionHeader(title = "Favourite photos") }
                if (viewMode == "Grid") {
                    items(favPhotos.chunked(3), key = { "fp_${it.first().id}" }) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                            row.forEach { m ->
                                PhotoThumbnail(
                                    uri = m.contentUri,
                                    contentDescription = m.displayName,
                                    onClick = { onOpenPhoto(m.id) },
                                    modifier = Modifier.weight(1f).aspectRatio(1f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    items(favPhotos, key = { "fpl_${it.id}" }) { m ->
                        ActionRow(title = m.displayName, subtitle = DateTimeUtils.formatShortDate(m.dateTaken), thumbnailUri = m.contentUri, onClick = { onOpenPhoto(m.id) })
                    }
                }
            }

            if ((filterType == "All" || filterType == "Screenshots") && favShots.isNotEmpty()) {
                item { SectionHeader(title = "Saved screenshots") }
                if (viewMode == "Grid") {
                    items(favShots.chunked(3), key = { "fs_${it.first().id}" }) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                            row.forEach { m ->
                                PhotoThumbnail(
                                    uri = m.contentUri,
                                    contentDescription = m.displayName,
                                    onClick = { onOpenPhoto(m.id) },
                                    modifier = Modifier.weight(1f).aspectRatio(0.84f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    items(favShots, key = { "fsl_${it.id}" }) { m ->
                        ActionRow(title = m.displayName, subtitle = DateTimeUtils.formatShortDate(m.dateTaken), thumbnailUri = m.contentUri, onClick = { onOpenPhoto(m.id) })
                    }
                }
            }

            if (filterType == "All" && pinnedTasks.isNotEmpty()) {
                item { SectionHeader(title = "Pinned tasks") }
                items(pinnedTasks, key = { "pt_${it.id}" }) { t ->
                    TaskCard(
                        title = t.title,
                        subtitle = t.category,
                        priority = t.priority,
                        completed = t.isCompleted,
                        sourceImageUri = t.sourceMediaUri,
                        onToggleComplete = { onToggleTaskComplete(t.id) },
                        onClick = { onOpenTask(t.id) }
                    )
                }
            }

            if ((filterType == "All" || filterType == "Notes") && filteredTexts.isNotEmpty()) {
                item { SectionHeader(title = "Saved text") }
                items(filteredTexts, key = { "txt_${it.id}" }) { note ->
                    val content = if (note.isSensitive && hideSensitivePreviews) "Hidden by ContextGuard AI" else note.content.take(80)
                    ActionRow(title = note.title, subtitle = content, icon = GmIcons.Text, showChevron = false)
                }
            }

            if (favourites.isNotEmpty()) {
                item {
                    SecondaryButton(
                        text = "Remove from favourites",
                        onClick = { removeTarget = favourites.first() }
                    )
                }
            }
        }
    }

    removeTarget?.let { target ->
        ConfirmationDialog(
            title = "Remove favourite?",
            message = "Remove \"${target.title}\" from favourites? The original photo remains in your gallery.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                onRemoveFavourite(target)
                removeTarget = null
            },
            onDismiss = { removeTarget = null }
        )
    }
}
