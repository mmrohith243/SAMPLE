package com.gallerymind.ai.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.SearchHistoryEntity
import com.gallerymind.ai.data.repository.SmartSearchResults
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GalleryMindSearchBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.components.TaskCard
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons

/**
 * SCREEN 26 — SMART SEARCH (Real Room FTS4 + LIKE search across OCR text, tasks, photos & notes)
 */
@Composable
fun SmartSearchScreen(
    query: String,
    results: SmartSearchResults,
    history: List<SearchHistoryEntity>,
    hideSensitivePreviews: Boolean,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onOpenExtractedText: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskComplete: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var filterTab by remember { mutableStateOf("All") }
    val suggestions = listOf("Computer Vision assignment", "Exam timetable", "Project review", "Lab record")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "Smart search", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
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
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "Search photos, OCR text and tasks",
                    onSearch = { onQueryChange(query) }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("All", "Images", "Tasks", "Dates").forEach { tab ->
                        GmFilterChip(text = tab, selected = filterTab == tab, onClick = { filterTab = tab }, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (query.isBlank()) {
                if (history.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Recent searches")
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            history.take(6).forEach { entry ->
                                GmFilterChip(text = entry.query, selected = false, onClick = { onQueryChange(entry.query) })
                            }
                        }
                    }
                }
                item {
                    SectionHeader(title = "Try searching for")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { s ->
                            ActionRow(title = s, icon = GmIcons.Search, onClick = { onQueryChange(s) })
                        }
                    }
                }
            } else {
                val showImages = filterTab == "All" || filterTab == "Images"
                val showTasks = filterTab == "All" || filterTab == "Tasks" || filterTab == "Dates"
                val matchedImages = (results.screenshots + results.photos).distinctBy { it.id }

                val nothingFound = matchedImages.isEmpty() && results.tasks.isEmpty() && results.analyses.isEmpty() && results.savedTexts.isEmpty()
                if (nothingFound) {
                    item {
                        EmptyState(
                            title = "No results for \"$query\"",
                            subtitle = "Try another keyword or scan more screenshots so their OCR text becomes searchable.",
                            icon = GmIcons.Search
                        )
                    }
                }
                if (showImages && matchedImages.isNotEmpty()) {
                    item { SectionHeader(title = "Matching screenshots & photos") }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                            matchedImages.take(3).forEach { item ->
                                PhotoThumbnail(
                                    uri = item.contentUri,
                                    contentDescription = item.displayName,
                                    onClick = { onOpenPhoto(item.id) },
                                    modifier = Modifier.weight(1f).aspectRatio(0.85f)
                                )
                            }
                            repeat((3 - matchedImages.take(3).size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                if (showTasks && results.tasks.isNotEmpty()) {
                    item { SectionHeader(title = "Related tasks") }
                    items(results.tasks, key = { "st_${it.id}" }) { task ->
                        val sub = task.dueDateMillis?.let {
                            "${DateTimeUtils.formatShortDate(it)}, ${DateTimeUtils.formatTime(it)}   •   ${task.category}"
                        } ?: task.category
                        TaskCard(
                            title = task.title,
                            subtitle = sub,
                            priority = task.priority,
                            completed = task.isCompleted,
                            sourceImageUri = task.sourceMediaUri,
                            isSensitiveBlurred = hideSensitivePreviews && task.isSensitive,
                            onToggleComplete = { onToggleTaskComplete(task.id) },
                            onClick = { onOpenTask(task.id) }
                        )
                    }
                }
                if (results.analyses.isNotEmpty()) {
                    item { SectionHeader(title = "Recognised text") }
                    items(results.analyses, key = { "sa_${it.id}" }) { analysis ->
                        val snippet = if (analysis.hasSensitiveInfo && hideSensitivePreviews) {
                            "Hidden by ContextGuard AI"
                        } else {
                            analysis.normalizedText.lineSequence().firstOrNull().orEmpty().take(72)
                        }
                        ActionRow(
                            title = analysis.suggestedTitle.ifBlank { snippet },
                            subtitle = analysis.detectedDeadlineMillis?.let { DateTimeUtils.formatFullDate(it) } ?: analysis.detectedCategory,
                            icon = GmIcons.Text,
                            onClick = { onOpenExtractedText(analysis.mediaId) }
                        )
                    }
                }
                if (results.savedTexts.isNotEmpty()) {
                    item { SectionHeader(title = "Saved notes") }
                    items(results.savedTexts, key = { "sn_${it.id}" }) { note ->
                        ActionRow(
                            title = note.title,
                            subtitle = note.content.take(70),
                            icon = GmIcons.Text,
                            showChevron = false
                        )
                    }
                }
            }
        }
    }
}
