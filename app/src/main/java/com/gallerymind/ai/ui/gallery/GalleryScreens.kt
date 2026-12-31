package com.gallerymind.ai.ui.gallery

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.AlbumEntity
import com.gallerymind.ai.data.entity.AlbumMediaCrossRef
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.ui.BatchScanState
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.AlbumCard
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GalleryMindSearchBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientAIButton
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType

/**
 * SCREEN 08 — SMART GALLERY
 */
@Composable
fun SmartGalleryScreen(
    allMedia: List<MediaItemEntity>,
    deletedMedia: List<MediaItemEntity>,
    analysedMap: Map<Long, ScreenshotAnalysisEntity>,
    activeAlbumFilter: String?,
    albumCrossRefs: List<AlbumMediaCrossRef>,
    albums: List<AlbumEntity>,
    isSyncing: Boolean,
    hideSensitivePreviews: Boolean,
    onClearAlbumFilter: () -> Unit,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onPickImages: (List<Uri>) -> Unit,
    onRefreshGallery: () -> Unit,
    onBatchAnalyze: (List<Long>) -> Unit,
    onAddToAlbum: (albumId: Long, mediaIds: List<Long>) -> Unit,
    onRestoreDeleted: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var selectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var sortNewest by remember { mutableStateOf(true) }
    var showAlbumPicker by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris -> if (uris.isNotEmpty()) onPickImages(uris) }

    val isRecentlyDeleted = activeAlbumFilter == "Recently Deleted"
    val filtered = remember(allMedia, deletedMedia, activeAlbumFilter, albumCrossRefs, albums, analysedMap, sortNewest) {
        val base = when (activeAlbumFilter) {
            null -> allMedia
            "Recently Deleted" -> deletedMedia
            "Screenshots" -> allMedia.filter { it.isScreenshot }
            "Favourites" -> allMedia.filter { it.isFavourite }
            "AI Organised" -> allMedia.filter { it.id in analysedMap }
            "Camera" -> allMedia.filter { it.bucketName.contains("camera", true) }
            "Downloads" -> allMedia.filter { it.bucketName.contains("download", true) }
            "Documents" -> allMedia.filter {
                it.bucketName.contains("doc", true) || analysedMap[it.id]?.detectedCategory == "Documents"
            }
            "College Notes" -> allMedia.filter {
                it.bucketName.contains("college", true) || it.bucketName.contains("note", true) ||
                    analysedMap[it.id]?.detectedCategory == "Education"
            }
            else -> {
                val targetAlbum = albums.firstOrNull { it.name == activeAlbumFilter }
                val memberIds = if (targetAlbum != null) {
                    albumCrossRefs.filter { it.albumId == targetAlbum.id }.map { it.mediaId }.toSet()
                } else emptySet()
                allMedia.filter { it.id in memberIds || it.bucketName.equals(activeAlbumFilter, true) }
            }
        }
        if (sortNewest) base.sortedByDescending { it.dateTaken } else base.sortedBy { it.dateTaken }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { DateTimeUtils.formatGalleryGroupLabel(it.dateTaken) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = activeAlbumFilter ?: "Smart Gallery",
            onBack = {
                if (activeAlbumFilter != null) onClearAlbumFilter() else onBack()
            },
            trailingIcon = GmIcons.Search,
            onTrailingClick = onOpenSearch
        )

        if (isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.primaryBlue)
        }

        Column(modifier = Modifier.padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = "Photos",
                    selected = true,
                    onClick = { onClearAlbumFilter() },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Albums",
                    selected = false,
                    onClick = onOpenAlbums,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = if (selectionMode) "Done (${selectedIds.size})" else "Select",
                    selected = selectionMode,
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selectedIds.clear()
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = if (sortNewest) "Newest" else "Oldest",
                    selected = false,
                    onClick = { sortNewest = !sortNewest },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Add",
                    selected = false,
                    leadingIcon = GmIcons.Add,
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectionMode && selectedIds.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GradientAIButton(
                    text = "Analyse (${selectedIds.size})",
                    onClick = {
                        onBatchAnalyze(selectedIds.toList())
                        selectionMode = false
                        selectedIds.clear()
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "To album",
                    onClick = { showAlbumPicker = true },
                    modifier = Modifier.weight(0.8f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = if (isRecentlyDeleted) "Trash is empty" else "No images found",
                    subtitle = if (isRecentlyDeleted) "Deleted items appear here for quick recovery."
                    else "Tap Add to choose photos via Android Photo Picker or refresh MediaStore.",
                    icon = GmIcons.Gallery,
                    actionText = if (isRecentlyDeleted) null else "Choose Photos",
                    onAction = if (isRecentlyDeleted) null else ({
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = GalleryMindTokens.ScreenHorizontalPadding,
                    end = GalleryMindTokens.ScreenHorizontalPadding,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (dateHeader, itemsInGroup) ->
                    item(key = "hdr_$dateHeader") {
                        SectionHeader(
                            title = dateHeader,
                            actionLabel = if (!isRecentlyDeleted) "Refresh" else null,
                            onAction = if (!isRecentlyDeleted) onRefreshGallery else null
                        )
                    }
                    val chunked = itemsInGroup.chunked(3)
                    items(chunked, key = { row -> "row_${row.first().id}" }) { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { media ->
                                val isSel = media.id in selectedIds
                                val analysis = analysedMap[media.id]
                                PhotoThumbnail(
                                    uri = media.contentUri,
                                    contentDescription = media.displayName,
                                    isAnalysed = analysis != null,
                                    isSelected = isSel,
                                    selectionMode = selectionMode,
                                    blurSensitive = hideSensitivePreviews && analysis?.hasSensitiveInfo == true,
                                    onClick = {
                                        if (isRecentlyDeleted) {
                                            onRestoreDeleted(media.id)
                                        } else if (selectionMode) {
                                            if (isSel) selectedIds.remove(media.id) else selectedIds.add(media.id)
                                        } else {
                                            onOpenPhoto(media.id)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }

    if (showAlbumPicker) {
        val customAlbums = albums.filter { !it.isSystem }
        InfoOverlayDialog(
            title = "Add to album",
            message = if (customAlbums.isEmpty()) "Create a custom album in the Albums tab first."
            else "Choose a destination album for ${selectedIds.size} selected images.",
            primaryText = "Close",
            secondaryText = null,
            onPrimary = { showAlbumPicker = false },
            onDismiss = { showAlbumPicker = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                customAlbums.forEach { album ->
                    ActionRow(
                        title = album.name,
                        icon = GmIcons.Gallery,
                        onClick = {
                            onAddToAlbum(album.id, selectedIds.toList())
                            selectionMode = false
                            selectedIds.clear()
                            showAlbumPicker = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * SCREEN 09 — ALBUMS
 */
@Composable
fun AlbumsScreen(
    albums: List<AlbumEntity>,
    albumCrossRefs: List<AlbumMediaCrossRef>,
    allMedia: List<MediaItemEntity>,
    deletedMedia: List<MediaItemEntity>,
    analysedMap: Map<Long, ScreenshotAnalysisEntity>,
    onBack: () -> Unit,
    onOpenPhotosTab: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenScan: () -> Unit,
    onCreateAlbum: (String) -> Unit,
    onRenameAlbum: (Long, String) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var showCreateDialog by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<AlbumEntity?>(null) }
    var renameValue by remember { mutableStateOf("") }

    data class AlbumTile(
        val entity: AlbumEntity,
        val count: Int,
        val coverUri: String?,
        val icon: androidx.compose.ui.graphics.vector.ImageVector
    )

    val tiles = remember(albums, albumCrossRefs, allMedia, deletedMedia, analysedMap) {
        albums.map { album ->
            val matched = when (album.name) {
                "Camera" -> allMedia.filter { it.bucketName.contains("camera", true) }
                "Screenshots" -> allMedia.filter { it.isScreenshot }
                "Downloads" -> allMedia.filter { it.bucketName.contains("download", true) }
                "Favourites" -> allMedia.filter { it.isFavourite }
                "Documents" -> allMedia.filter {
                    it.bucketName.contains("doc", true) || analysedMap[it.id]?.detectedCategory == "Documents"
                }
                "College Notes" -> allMedia.filter {
                    it.bucketName.contains("college", true) || it.bucketName.contains("note", true) ||
                        analysedMap[it.id]?.detectedCategory == "Education"
                }
                "AI Organised" -> allMedia.filter { it.id in analysedMap }
                "Recently Deleted" -> deletedMedia
                else -> {
                    val ids = albumCrossRefs.filter { it.albumId == album.id }.map { it.mediaId }.toSet()
                    allMedia.filter { it.id in ids }
                }
            }
            val icon = when (album.name) {
                "Favourites" -> GmIcons.Heart
                "AI Organised" -> GmIcons.Scan
                "Screenshots" -> GmIcons.Camera
                "Documents" -> GmIcons.Text
                else -> GmIcons.Gallery
            }
            AlbumTile(album, matched.size, album.coverMediaUri ?: matched.firstOrNull()?.contentUri, icon)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Albums",
            onBack = onBack,
            trailingIcon = GmIcons.Scan,
            onTrailingClick = onOpenScan
        )
        Column(modifier = Modifier.padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(text = "Photos", selected = false, onClick = onOpenPhotosTab, modifier = Modifier.weight(1f))
                GmFilterChip(text = "Albums", selected = true, onClick = {}, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = "Create album", onClick = { showCreateDialog = true }, leadingIcon = GmIcons.Add)
            Spacer(Modifier.height(12.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = GalleryMindTokens.ScreenHorizontalPadding,
                end = GalleryMindTokens.ScreenHorizontalPadding,
                bottom = 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tiles, key = { it.entity.id }) { tile ->
                AlbumCard(
                    title = tile.entity.name,
                    countText = "${tile.count} ${if (tile.count == 1) "image" else "images"}",
                    coverUri = tile.coverUri,
                    fallbackIcon = tile.icon,
                    onClick = { onOpenAlbum(tile.entity.name) },
                    onRenameClick = if (!tile.entity.isSystem) {
                        {
                            renameTarget = tile.entity
                            renameValue = tile.entity.name
                        }
                    } else null
                )
            }
        }
    }

    if (showCreateDialog) {
        ConfirmationDialog(
            title = "New album",
            message = "Create a virtual album without duplicating image files.",
            confirmText = "Create",
            onConfirm = {
                if (newAlbumName.isNotBlank()) {
                    onCreateAlbum(newAlbumName.trim())
                    newAlbumName = ""
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        ) {
            CustomTextField(
                label = "Album name",
                value = newAlbumName,
                onValueChange = { newAlbumName = it },
                placeholder = "e.g., College memories"
            )
        }
    }

    renameTarget?.let { target ->
        ConfirmationDialog(
            title = "Rename album",
            message = "",
            confirmText = "Save",
            onConfirm = {
                onRenameAlbum(target.id, renameValue)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        ) {
            CustomTextField(
                label = "New name",
                value = renameValue,
                onValueChange = { renameValue = it }
            )
        }
    }
}

/**
 * SCREEN 10 — SCREENSHOTS
 */
@Composable
fun ScreenshotsScreen(
    screenshots: List<MediaItemEntity>,
    analysedMap: Map<Long, ScreenshotAnalysisEntity>,
    batchState: BatchScanState,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onBatchAnalyze: () -> Unit,
    onPickScreenshots: (List<Uri>) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var search by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("All") }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(15)
    ) { uris -> if (uris.isNotEmpty()) onPickScreenshots(uris) }

    val row1 = listOf("All", "Assignments", "Events", "Meetings")
    val row2 = listOf("Documents", "Analysed", "Unanalysed")

    val filtered = remember(screenshots, analysedMap, search, selectedChip) {
        screenshots.filter { shot ->
            val analysis = analysedMap[shot.id]
            val matchesQuery = search.isBlank() ||
                shot.displayName.contains(search, true) ||
                analysis?.extractedText?.contains(search, true) == true ||
                analysis?.suggestedTitle?.contains(search, true) == true
            val matchesChip = when (selectedChip) {
                "All" -> true
                "Assignments" -> analysis?.detectedCategory == "Education" ||
                    analysis?.normalizedText?.contains("assignment", true) == true
                "Events" -> analysis?.detectedCategory == "Events"
                "Meetings" -> analysis?.detectedCategory == "Meetings"
                "Documents" -> analysis?.detectedCategory == "Documents"
                "Analysed" -> analysis != null
                "Unanalysed" -> analysis == null
                else -> true
            }
            matchesQuery && matchesChip
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Screenshots",
            onBack = onBack,
            trailingIcon = GmIcons.Scan,
            onTrailingClick = onOpenScan
        )
        Column(modifier = Modifier.padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding)) {
            GalleryMindSearchBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search screenshots & OCR text",
                onSearch = onOpenSearch
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                row1.forEach { chip ->
                    GmFilterChip(text = chip, selected = selectedChip == chip, onClick = { selectedChip = chip })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                row2.forEach { chip ->
                    GmFilterChip(text = chip, selected = selectedChip == chip, onClick = { selectedChip = chip })
                }
            }
            Spacer(Modifier.height(12.dp))
            GradientAIButton(
                text = if (batchState.isRunning) {
                    "Analysing ${batchState.done}/${batchState.total}..."
                } else {
                    "Analyse screenshots"
                },
                onClick = {
                    if (screenshots.isEmpty()) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } else {
                        onBatchAnalyze()
                    }
                },
                leadingIcon = GmIcons.Scan
            )
            Spacer(Modifier.height(12.dp))
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = if (screenshots.isEmpty()) "No screenshots yet" else "No matching screenshots",
                    subtitle = if (screenshots.isEmpty()) "Import screenshots from your device to extract tasks and deadlines offline."
                    else "Try changing your filter chip or search term.",
                    icon = GmIcons.Camera,
                    actionText = if (screenshots.isEmpty()) "Import Screenshots" else null,
                    onAction = if (screenshots.isEmpty()) ({
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) else null
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = GalleryMindTokens.ScreenHorizontalPadding,
                    end = GalleryMindTokens.ScreenHorizontalPadding,
                    bottom = 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing),
                verticalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { shot ->
                    val analysis = analysedMap[shot.id]
                    PhotoThumbnail(
                        uri = shot.contentUri,
                        contentDescription = shot.displayName,
                        isAnalysed = analysis != null,
                        blurSensitive = hideSensitivePreviews && analysis?.hasSensitiveInfo == true,
                        onClick = { onOpenPhoto(shot.id) },
                        modifier = Modifier.aspectRatio(0.74f)
                    )
                }
            }
        }
    }
}

/**
 * SCREEN 11 — PHOTO VIEWER (Dark immersive #101522 background)
 */
@Composable
fun PhotoViewerScreen(
    mediaId: Long,
    allMedia: List<MediaItemEntity>,
    onBack: () -> Unit,
    onToggleFavourite: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAnalyseWithAi: (Long) -> Unit,
    onExtractText: (Long) -> Unit,
    onCreateTask: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val context = LocalContext.current
    val initialIndex = remember(mediaId, allMedia) {
        allMedia.indexOfFirst { it.id == mediaId }.coerceAtLeast(0)
    }

    if (allMedia.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(colors.viewerBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { allMedia.size })
    val current = allMedia.getOrNull(pagerState.currentPage) ?: allMedia.first()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var scale by remember(current.id) { mutableFloatStateOf(1f) }
    var offset by remember(current.id) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.viewerBg)
            .navigationBarsPadding()
    ) {
        CustomTopAppBar(
            title = "Photo viewer",
            darkSurface = true,
            onBack = onBack,
            trailingIcon = if (current.isFavourite) GmIcons.HeartFilled else GmIcons.Heart,
            trailingTint = if (current.isFavourite) Color(0xFFEF4444) else Color.White,
            onTrailingClick = { onToggleFavourite(current.id) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding)
        ) {
            Text(
                text = DateTimeUtils.formatDateTimeSummary(current.dateTaken),
                style = GmType.Label.copy(color = Color.White),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = scale <= 1.05f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
            ) { page ->
                val item = allMedia[page]
                val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                    val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                    scale = nextScale
                    offset = if (nextScale > 1f) offset + panChange else Offset.Zero
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.4f
                                }
                            })
                        }
                        .transformable(state = transformState),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = Uri.parse(item.contentUri),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = if (page == pagerState.currentPage) scale else 1f,
                                scaleY = if (page == pagerState.currentPage) scale else 1f,
                                translationX = if (page == pagerState.currentPage) offset.x else 0f,
                                translationY = if (page == pagerState.currentPage) offset.y else 0f
                            )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            val resText = if (current.width > 0 && current.height > 0) "${current.width} × ${current.height}" else "Image"
            val kind = if (current.isScreenshot) "Screenshot" else "Photo"
            Text(
                text = "$kind   •   $resText   •   ${DateTimeUtils.formatFileSize(current.sizeBytes)}",
                style = GmType.Body,
                color = Color(0xFFCBD5E1)
            )
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = if (scale > 1.2f) "Reset" else "Zoom",
                    selected = scale > 1.2f,
                    onClick = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else scale = 2.4f
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Share",
                    selected = false,
                    onClick = {
                        runCatching {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = current.mimeType
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(current.contentUri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share image"))
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Delete",
                    selected = false,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(22.dp))
            GradientAIButton(
                text = "Analyse with AI",
                onClick = { onAnalyseWithAi(current.id) },
                leadingIcon = GmIcons.Scan
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = "Extract text",
                onClick = { onExtractText(current.id) },
                containerColor = Color(0xFF1E293B),
                textColor = Color(0xFF82ADFF)
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Create task",
                onClick = { onCreateTask(current.id) }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete this item?",
            message = "Move this item to Recently Deleted inside GalleryMind AI. Original device files remain untouched.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(current.id)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
