package com.tokinote.app.ui.notes

import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.data.AlbumFolder
import com.tokinote.app.data.AppSettings
import com.tokinote.app.data.Label
import com.tokinote.app.data.Note
import com.tokinote.app.data.NoteGroup
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val albumFolderDate = DateTimeFormatter.ofPattern("M月d日创建", Locale.CHINA)

@Composable
fun TimelineScreen(
    notes: List<Note>,
    groups: List<NoteGroup>,
    folders: List<AlbumFolder>,
    labels: List<Label>,
    settings: AppSettings,
    groupId: String? = null,
    initiallyShowingAlbum: Boolean = false,
    onBack: (() -> Unit)? = null,
    contentPadding: PaddingValues,
    onOpenNote: (String) -> Unit,
    onOpenMedia: (String, Int) -> Unit,
    onOpenProfile: () -> Unit,
    onArchiveNote: (String) -> Unit,
    onTrashNote: (String) -> Unit,
    onCreateFolder: (String, Set<String>) -> AlbumFolder?,
    onUpdateFolder: (String, String, Set<String>) -> Boolean,
    onDeleteFolder: (String) -> Unit,
    onPreviewVisibilityChange: (Boolean) -> Unit = {},
) {
    var showingAlbum by rememberSaveable(groupId, initiallyShowingAlbum) { mutableStateOf(groupId == null && initiallyShowingAlbum) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var viewMode by rememberSaveable { mutableStateOf(HomeViewMode.List) }
    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var folderSheetOpen by rememberSaveable { mutableStateOf(false) }
    var editingFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var previewNote by remember { mutableStateOf<Note?>(null) }
    var previewBounds by remember { mutableStateOf<Rect?>(null) }

    val activeNotes = remember(notes) {
        notes.filter { !it.archived && it.deletedAt == null }.sortedByDescending { it.updatedAt }
    }
    val selectedGroup = groups.firstOrNull { it.id == groupId }
    val groupNotes = remember(activeNotes, groupId, selectedGroup) {
        if (groupId == null) activeNotes else activeNotes.filter { it.id in selectedGroup?.noteIds.orEmpty() }
    }
    val allPhotos = remember(activeNotes) {
        activeNotes.flatMap { note ->
            note.media.mapIndexed { index, path ->
                AlbumPhoto(
                    noteId = note.id,
                    path = path,
                    index = index,
                    date = note.journalDate,
                    noteTitle = note.title,
                )
            }
        }.let { photos ->
            photos.sortedByDescending { it.date }
        }
    }
    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val visiblePhotos = remember(allPhotos, selectedFolder) {
        if (selectedFolder == null) allPhotos else allPhotos.filter { it.path in selectedFolder.paths }
    }

    var headerHeight by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) { headerHeight.toDp() }
    val hazeState = rememberHazeState()

    LaunchedEffect(previewNote) { onPreviewVisibilityChange(previewNote != null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onPreviewVisibilityChange(false) }
    }


    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            if (!showingAlbum) {
                NoteFeed(
                    notes = groupNotes,
                    labels = labels,
                    showTime = settings.showTime,
                    viewMode = viewMode,
                    contentPadding = contentPadding,
                    topInset = headerInset,
                    listTitle = when {
                        selectedGroup != null -> selectedGroup.name
                        else -> stringResource(R.string.drawer_all_notes)
                    },
                    onOpenNote = onOpenNote,
                    onLongPress = { note, bounds ->
                        previewNote = note
                        previewBounds = bounds
                    },
                )

            } else {
                AlbumContent(
                    photos = visiblePhotos,
                    viewMode = viewMode,
                    contentPadding = contentPadding,
                    topInset = headerInset,
                    title = selectedFolder?.name ?: stringResource(R.string.drawer_all_photos),
                    subtitle = selectedFolder?.let {
                        Instant.ofEpochMilli(it.createdAt)
                            .atZone(ZoneId.systemDefault())
                            .format(albumFolderDate)
                    },
                    onOpenMedia = onOpenMedia,
                )

            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeight = it.height },
            contentAlignment = Alignment.TopCenter,
        ) {
            // 页眉玻璃件（菜单钮 / 搜索胶囊 / 头像）采样本页
            // hazeState，须覆盖外壳提供的 LocalHazeState。
            CompositionLocalProvider(LocalHazeState provides hazeState) {
                Column {
                    TopSearchBar(
                        onOpenSearch = { searchOpen = true },
                        viewMode = viewMode,
                        onToggleView = {
                            viewMode = if (viewMode == HomeViewMode.List) HomeViewMode.Grid else HomeViewMode.List
                        },
                        avatarEmoji = settings.avatarEmoji,
                        avatarPath = settings.avatarPath,
                        onBack = onBack,
                        onAvatar = onOpenProfile,
                    )
                    if (groupId == null) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HomeModeCapsule(
                                label = stringResource(R.string.nav_notes),
                                icon = Icons.Rounded.StickyNote2,
                                selected = !showingAlbum,
                                onClick = { showingAlbum = false },
                            )
                            HomeModeCapsule(
                                label = stringResource(R.string.nav_album),
                                icon = Icons.Rounded.Collections,
                                selected = showingAlbum,
                                onClick = { showingAlbum = true },
                            )
                        }
                    }
                    if (showingAlbum) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(selectedFolder == null, { selectedFolderId = null }, { Text(stringResource(R.string.drawer_all_photos)) })
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = folder.id == selectedFolderId,
                                    onClick = { selectedFolderId = folder.id },
                                    label = { Text(folder.name, maxLines = 1) },
                                )
                            }
                            if (selectedFolder != null) {
                                TextButton(onClick = {
                                    editingFolderId = selectedFolder.id
                                    folderSheetOpen = true
                                }) { Text(stringResource(R.string.folder_edit)) }
                            }
                            TextButton(onClick = {
                                editingFolderId = null
                                folderSheetOpen = true
                            }) { Text(stringResource(R.string.folder_add)) }
                        }
                    }
                }
            }
        }
        if (searchOpen) {
            val emptyTitle = stringResource(R.string.note_search_untitled)
            val clean = query.trim()
            val results = remember(clean, groupNotes, visiblePhotos, showingAlbum, emptyTitle) {
                if (clean.isBlank()) emptyList()
                else if (showingAlbum) {
                    val matchingNotes = groupNotes.asSequence().filter {
                        it.title.contains(clean, ignoreCase = true) || it.body.contains(clean, ignoreCase = true)
                    }.map { it.id }.toSet()
                    visiblePhotos.filter { it.noteId in matchingNotes }.map { photo ->
                        TimelineSearchResult(
                            "${photo.noteId}:${photo.index}", photo.noteTitle.ifBlank { emptyTitle },
                            photo.path.substringAfterLast('/'),
                        ) { onOpenMedia(photo.noteId, photo.index) }
                    }
                } else {
                    groupNotes.filter {
                        it.title.contains(clean, ignoreCase = true) || it.body.contains(clean, ignoreCase = true)
                    }.map { note ->
                        TimelineSearchResult(note.id, note.title.ifBlank { emptyTitle }, note.body) {
                            onOpenNote(note.id)
                        }
                    }
                }
            }
            TimelineSearchOverlay(
                query, results, hazeState, onQueryChange = { query = it },
                onClose = { searchOpen = false; query = "" },
            )
        }

    }

    if (folderSheetOpen) {
        AlbumFolderSheet(
            folder = editingFolderId?.let { id -> folders.firstOrNull { it.id == id } },
            photos = allPhotos,
            existingNames = folders.map { it.name },
            onDismiss = {
                folderSheetOpen = false
                editingFolderId = null
            },
            onSave = { name, paths ->
                val editing = editingFolderId
                if (editing == null) {
                    val created = onCreateFolder(name, paths)
                    if (created != null) {
                        showingAlbum = true
                        selectedFolderId = created.id
                        true
                    } else {
                        false
                    }
                } else {
                    onUpdateFolder(editing, name, paths)
                }
            },
            onDelete = editingFolderId?.let { id ->
                {
                    onDeleteFolder(id)
                    if (selectedFolderId == id) selectedFolderId = null
                }
            },
        )
    }

    previewNote?.let { note ->
        NotePreviewOverlay(
            note = note,
            labels = labels,
            sourceBounds = previewBounds,
            onDismiss = {
                previewNote = null
                previewBounds = null
            },
            onOpen = { id ->
                previewNote = null
                previewBounds = null
                onOpenNote(id)
            },
            onArchive = { id ->
                previewNote = null
                previewBounds = null
                onArchiveNote(id)
            },
            onTrash = { id ->
                previewNote = null
                previewBounds = null
                onTrashNote(id)
            },
        )
    }
}

@Composable
private fun NoteFeed(
    notes: List<Note>,
    labels: List<Label>,
    showTime: Boolean,
    viewMode: HomeViewMode,
    contentPadding: PaddingValues,
    topInset: androidx.compose.ui.unit.Dp,
    listTitle: String,
    onOpenNote: (String) -> Unit,
    onLongPress: (Note, Rect) -> Unit,
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    if (notes.isEmpty()) {
        EmptyHint(stringResource(R.string.no_entries))
        return
    }
    val pinned = notes.filter { it.pinned }
    val others = notes.filterNot { it.pinned }
    val padding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = topInset + 8.dp,
        // 外壳已为一级页底部让出 88dp 浮动底栏，这里只加内容间隔。
        bottom = contentPadding.calculateBottomPadding() + 16.dp,
    )
    if (viewMode == HomeViewMode.Grid) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = (maxWidth / 190.dp).toInt().coerceIn(2, 4)
            val gridGap = when {
                maxWidth >= 840.dp -> 20.dp
                maxWidth >= 600.dp -> 16.dp
                else -> 12.dp
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                contentPadding = padding,
                horizontalArrangement = Arrangement.spacedBy(gridGap),
                verticalArrangement = Arrangement.spacedBy(gridGap),
            ) {
            if (pinned.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(stringResource(R.string.section_pinned))
                }
                items(pinned, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        labels = labels,
                        showTime = showTime,
                        compact = true,
                        onClick = { onOpenNote(note.id) },
                        onLongPress = { rect -> onLongPress(note, rect) },
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(listTitle)
            }
            items(others, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    labels = labels,
                    showTime = showTime,
                    compact = true,
                    onClick = { onOpenNote(note.id) },
                    onLongPress = { rect -> onLongPress(note, rect) },
                )
            }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pinned.isNotEmpty()) {
                item(key = "pinned-header") {
                    SectionHeader(stringResource(R.string.section_pinned))
                }
                items(pinned, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        labels = labels,
                        showTime = showTime,
                        compact = false,
                        onClick = { onOpenNote(note.id) },
                        onLongPress = { rect -> onLongPress(note, rect) },
                    )
                }
            }
            item(key = "all-header") {
                SectionHeader(listTitle)
            }
            items(others, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    labels = labels,
                    showTime = showTime,
                    compact = false,
                    onClick = { onOpenNote(note.id) },
                    onLongPress = { rect -> onLongPress(note, rect) },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, letterSpacing = 0.2.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun AlbumContent(
    photos: List<AlbumPhoto>,
    viewMode: HomeViewMode,
    contentPadding: PaddingValues,
    topInset: androidx.compose.ui.unit.Dp,
    title: String,
    subtitle: String?,
    onOpenMedia: (String, Int) -> Unit,
) {
    if (photos.isEmpty()) {
        EmptyHint(stringResource(R.string.album_empty))
        return
    }
    val padding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = topInset + 8.dp,
        // 外壳已为一级页底部让出 88dp 浮动底栏，这里只加内容间隔。
        bottom = contentPadding.calculateBottomPadding() + 16.dp,
    )
    if (viewMode == HomeViewMode.Grid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AlbumHeader(title, subtitle, photos.size)
            }
            items(photos, key = { it.path }) { photo ->
                val image = rememberImage(photo.path)
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable(interactionSource = interaction, indication = null) {
                            onOpenMedia(photo.noteId, photo.index)
                        }
                        .pressScale(interaction, pressedScale = 0.95f),
                ) {
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "album-header") {
                AlbumHeader(title, subtitle, photos.size)
            }
            items(photos, key = { it.path }) { photo ->
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(interactionSource = interaction, indication = null) {
                            onOpenMedia(photo.noteId, photo.index)
                        }
                        .pressScale(interaction, pressedScale = 0.98f)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val image = rememberImage(photo.path)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        if (image != null) {
                            Image(
                                bitmap = image,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = photo.noteTitle.ifBlank { stringResource(R.string.note_untitled) },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = photo.date.dayLabel(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumHeader(title: String, subtitle: String?, count: Int) {
    Row(
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.entry_count, count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (subtitle != null) {
            Spacer(Modifier.weight(1f))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


/** Match the adjacent frosted filter/count capsules in the TokiFonts toolbar. */
@Composable
private fun HomeModeCapsule(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    val tint = if (selected) colors.primary else colors.onSurfaceVariant
    Box(
        modifier = Modifier.heightIn(min = 44.dp).clip(CircleShape)
            .selectable(selected = selected, interactionSource = interaction, indication = ripple(),
                role = Role.Tab, onClick = onClick)
            .pressScale(interaction),
        contentAlignment = Alignment.Center,
    ) {
        TokiScrollChipBackdrop(shape = CircleShape, modifier = Modifier.matchParentSize())
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
        }
    }
}
