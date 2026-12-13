package com.tokinote.app.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tokinote.app.R
import com.tokinote.app.data.AlbumFolder
import com.tokinote.app.data.Note
import com.tokinote.app.data.NoteGroup
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalChipShape
import com.tokinote.app.ui.theme.tokiPillColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val folderRowDate = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)

/**
 * 左侧悬浮导航抽屉：顶层 Tab（笔记 / 相册 / 统计）+ 可折叠的
 * 笔记分组与相册文件夹。分组不再出现在主页，主页只保留顶部
 * 搜索胶囊和内容。
 *
 * 设计重构第三阶段：抽屉本体是统一玻璃（32dp 模糊 + 45%
 * veil，由调用方以 [glass] 传入，采样 TimelineScreen 本页
 * hazeState；抽屉位于内容 hazeSource 盒之外的兄弟浮层，
 * 不被防递归抑制）。行改 Gboard 分组列表样式：一组一个
 * surfaceContainer 半透明容器，组内细分隔线从文字左缘起，
 * 选中行是底栏同款 pill 色。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GroupDrawer(
    open: Boolean,
    selectedTab: HomeTab,
    showAlbum: Boolean = true,
    groups: List<NoteGroup>,
    folders: List<AlbumFolder>,
    selectedGroupId: String?,
    selectedFolderId: String?,
    activeNotes: List<Note>,
    photos: List<AlbumPhoto>,
    topInset: Dp = 0.dp,
    glass: Modifier = Modifier,
    onDismiss: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onCreateGroup: () -> Unit,
    onEditGroup: (NoteGroup) -> Unit,
    onCreateFolder: () -> Unit,
    onEditFolder: (AlbumFolder) -> Unit,
) {
    BackHandler(enabled = open, onBack = onDismiss)
    var notesExpanded by rememberSaveable { mutableStateOf(true) }
    var albumExpanded by rememberSaveable { mutableStateOf(true) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val configuration = LocalConfiguration.current
    val wideLandscape = configuration.smallestScreenWidthDp >= 600 &&
        configuration.screenWidthDp > configuration.screenHeightDp

    Box(
        Modifier
            .fillMaxSize()
            .zIndex(3f)
            .padding(top = topInset)
            .navigationBarsPadding(),
    ) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(TokiMotion.scrimTween()),
            exit = fadeOut(TokiMotion.exitTween()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = TokiMotion.SCRIM_ALPHA))
                    .combinedClickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = onDismiss,
                        onLongClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = open,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = androidx.compose.animation.slideInHorizontally(
                initialOffsetX = { -it },
                animationSpec = TokiMotion.surfaceEnter(),
            ) + fadeIn(TokiMotion.fade()),
            exit = androidx.compose.animation.slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = TokiMotion.menuExit(),
            ) + fadeOut(TokiMotion.exitTween()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (wideLandscape) 0.30f else 0.68f)
                    .widthIn(max = if (wideLandscape) 260.dp else 320.dp)
                    .padding(start = 16.dp, top = 12.dp, bottom = 16.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(34.dp),
                    ),
            ) {
                // 玻璃只画一层（统一配方自带 veil），不再叠加
                // 半透明实色，多层叠加会让模糊发闷。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(glass),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = "TokiNote",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 31.sp,
                            lineHeight = 35.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Spacer(Modifier.height(20.dp))

                    DrawerGroup {
                        DrawerTabRow(
                            label = stringResource(R.string.nav_notes),
                            icon = Icons.Filled.StickyNote2,
                            selected = selectedTab == HomeTab.Notes,
                            divider = true,
                            onClick = { onSelectTab(HomeTab.Notes) },
                        )
                        if (showAlbum) {
                            DrawerTabRow(
                                label = stringResource(R.string.nav_album),
                                icon = Icons.Filled.Photo,
                                selected = selectedTab == HomeTab.Album,
                                divider = true,
                                onClick = { onSelectTab(HomeTab.Album) },
                            )
                        }
                        DrawerTabRow(
                            label = stringResource(R.string.tab_stats),
                            icon = Icons.Filled.BarChart,
                            selected = selectedTab == HomeTab.Stats,
                            divider = false,
                            onClick = { onSelectTab(HomeTab.Stats) },
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    CollapsibleHeader(
                        title = stringResource(R.string.drawer_notes_section),
                        expanded = notesExpanded,
                        onToggle = { notesExpanded = !notesExpanded },
                    )
                    AnimatedVisibility(
                        visible = notesExpanded,
                        enter = expandVertically(
                            animationSpec = TokiMotion.standard(),
                        ) + fadeIn(TokiMotion.fade()),
                        exit = shrinkVertically(
                            animationSpec = TokiMotion.menuExit(),
                        ) + fadeOut(TokiMotion.exitTween()),
                    ) {
                        DrawerGroup {
                            DrawerRow(
                                label = stringResource(R.string.drawer_all_notes),
                                icon = Icons.Filled.StickyNote2,
                                selected = selectedTab == HomeTab.Notes && selectedGroupId == null,
                                count = activeNotes.size,
                                divider = true,
                                onClick = { onSelectGroup(null) },
                            )
                            groups.forEach { group ->
                                DrawerRow(
                                    label = group.name,
                                    icon = Icons.Filled.Label,
                                    selected = selectedTab == HomeTab.Notes &&
                                        selectedGroupId == group.id,
                                    count = activeNotes.count { it.id in group.noteIds },
                                    divider = true,
                                    onClick = { onSelectGroup(group.id) },
                                    onLongClick = { onEditGroup(group) },
                                )
                            }
                            CreateRow(
                                label = stringResource(R.string.group_add),
                                onClick = onCreateGroup,
                            )
                        }
                    }

                    if (showAlbum) {
                        Spacer(Modifier.height(10.dp))
                        CollapsibleHeader(
                            title = stringResource(R.string.drawer_album_section),
                            expanded = albumExpanded,
                            onToggle = { albumExpanded = !albumExpanded },
                        )
                        AnimatedVisibility(
                            visible = albumExpanded,
                            enter = expandVertically(
                                animationSpec = TokiMotion.standard(),
                            ) + fadeIn(TokiMotion.fade()),
                            exit = shrinkVertically(
                                animationSpec = TokiMotion.menuExit(),
                            ) + fadeOut(TokiMotion.exitTween()),
                        ) {
                            DrawerGroup {
                                DrawerRow(
                                    label = stringResource(R.string.drawer_all_photos),
                                    icon = Icons.Filled.Photo,
                                    selected = selectedTab == HomeTab.Album &&
                                        selectedFolderId == null,
                                    count = photos.size,
                                    divider = true,
                                    onClick = { onSelectFolder(null) },
                                )
                                folders.forEach { folder ->
                                    DrawerRow(
                                        label = folder.name,
                                        icon = Icons.Filled.Folder,
                                        selected = selectedTab == HomeTab.Album &&
                                            selectedFolderId == folder.id,
                                        count = folder.paths.size,
                                        subtitle = Instant.ofEpochMilli(folder.createdAt)
                                            .atZone(ZoneId.systemDefault())
                                            .format(folderRowDate),
                                        divider = true,
                                        onClick = { onSelectFolder(folder.id) },
                                        onLongClick = { onEditFolder(folder) },
                                    )
                                }
                                CreateRow(
                                    label = stringResource(R.string.folder_add),
                                    onClick = onCreateFolder,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.drawer_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

/** 分组容器：玻璃之上一层半透明 surfaceContainer，行在其中。 */
@Composable
private fun DrawerGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
            .padding(6.dp),
    ) {
        content()
    }
}

/** 组内细分隔线：从文字左缘起（让过图标位），右端留边。 */
@Composable
private fun DrawerDivider(startInset: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = 14.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    )
}

@Composable
private fun DrawerTabRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    divider: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val content = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LocalChipShape.current)
            .background(if (selected) tokiPillColor() else Color.Transparent)
            .pressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = content,
        )
    }
    if (divider) DrawerDivider(startInset = 46.dp)
}

@Composable
private fun CollapsibleHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = TokiMotion.smallControl(),
        label = "drawerSectionArrow",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LocalChipShape.current)
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(17.dp)
                .graphicsLayer { rotationZ = rotation },
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    count: Int,
    subtitle: String? = null,
    divider: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val content = MaterialTheme.colorScheme.onSurface
    val secondary = if (selected) {
        content.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LocalChipShape.current)
            .background(if (selected) tokiPillColor() else Color.Transparent)
            .pressScale(interaction, pressedScale = 0.98f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondary,
                )
            }
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = secondary,
        )
    }
    if (divider) DrawerDivider(startInset = 45.dp)
}

@Composable
private fun CreateRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LocalChipShape.current)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
