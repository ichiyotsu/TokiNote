package com.tokinote.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tokinote.app.R
import com.tokinote.app.data.AppViewModel
import com.tokinote.app.data.FocusComponent
import com.tokinote.app.ui.components.AvatarButton
import com.tokinote.app.ui.components.ExpressiveTopBar
import com.tokinote.app.ui.components.FloatingNavBar
import com.tokinote.app.ui.components.NavActionButton
import com.tokinote.app.ui.components.NavBarEntry
import com.tokinote.app.ui.components.PredictiveBackPreview
import com.tokinote.app.ui.components.predictiveBackTransform
import com.tokinote.app.ui.components.rememberPredictiveBackState
import com.tokinote.app.ui.focus.FocusMode
import com.tokinote.app.ui.focus.FocusScreen
import com.tokinote.app.ui.focus.FocusSummaryScreen
import com.tokinote.app.ui.focus.FocusViewModel
import com.tokinote.app.ui.focus.TimerSettingsScreen
import com.tokinote.app.ui.notes.AlbumScreen
import com.tokinote.app.ui.notes.CalendarScreen
import com.tokinote.app.ui.notes.JournalEditorScreen
import com.tokinote.app.ui.notes.MediaViewerScreen
import com.tokinote.app.ui.notes.TimelineScreen
import com.tokinote.app.ui.settings.ArchiveListScreen
import com.tokinote.app.ui.settings.SettingsSheet
import com.tokinote.app.ui.settings.UpdateAnnouncementHost
import com.tokinote.app.ui.theme.LocalBackdropBlur
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.tokiChromeGlassModifier
import com.tokinote.app.ui.theme.tokiPageBackground
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * 应用外壳（设计重构第二阶段，TokiUI for Music 结构）：
 * 根 Box（纯页底色）→ 内容层 AnimatedContent 挂唯一
 * hazeSource → 兄弟浮层（顶部标题栏、底部胶囊 + 新建钮、
 * 设置 sheet、抽屉 scrim）。玻璃件全部在 hazeSource 子树
 * 之外（hazeBlur 在 source 子树内会被抑制成平 veil）。
 *
 * 一级页只有笔记 / 专注 / 相册；设置改为两档 sheet，头像
 * 入口在标题栏右侧（笔记页由其 TopSearchBar 头像经
 * onOpenSettings 回调）。底栏独立圆钮恒为新建笔记。
 */
@Composable
fun TokiNoteApp(viewModel: AppViewModel) {
    val context = LocalContext.current
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    var componentRevision by remember { mutableIntStateOf(0) }
    val focusInstalled = remember(settings.focusComponentEnabled, componentRevision) {
        FocusComponent.installed(context)
    }
    val focusAvailable = settings.focusComponentEnabled && focusInstalled
    // 相册组件是内置功能，不需要下载；开关一开，相册就从侧边栏移到底栏。
    val albumAvailable = settings.albumComponentEnabled

    val focusViewModel: FocusViewModel = viewModel()
    val focusState by focusViewModel.state.collectAsStateWithLifecycle()
    val hazeState = rememberHazeState()
    // 全 App 玻璃统一配方：32dp 模糊 + 45% veil（Sources 输入，
    // 禁止 Backdrop）。底栏 / 独立钮 / 编辑页顶栏共用同一份。
    val chromeGlass = tokiChromeGlassModifier(hazeState)

    LaunchedEffect(settings) { focusViewModel.configure(settings) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, focusViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) focusViewModel.sync()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val backStack = rememberSaveable(
        saver = listSaver(
            save = { stack -> stack.map { it.encode() } },
            restore = { saved ->
                saved.mapNotNull(::decodeDest).toMutableStateList()
                    .takeIf { it.isNotEmpty() }
                    ?: mutableStateListOf(Dest.Notes)
            },
        ),
    ) { mutableStateListOf<Dest>(Dest.Notes) }
    val current = backStack.lastOrNull() ?: Dest.Notes
    // selectedTab 映射：Timer / FocusSummary 归专注；归档 / 回收站
    // 原归设置，设置改 sheet 后归笔记；编辑 / 日历 / 媒体归笔记；
    // 旧设置目标（恢复拦截前短暂存在）归笔记。
    val selectedTab: Dest = when (current) {
        Dest.Timer, Dest.FocusSummary -> Dest.Focus
        Dest.Archive, Dest.Trash -> Dest.Notes
        is Dest.Editor, Dest.Calendar, is Dest.MediaViewer -> Dest.Notes
        Dest.Settings, is Dest.SettingsDetail -> Dest.Notes
        else -> current
    }
    LaunchedEffect(focusAvailable) {
        if (!focusAvailable && backStack.any {
                it == Dest.Focus || it == Dest.FocusSummary || it == Dest.Timer
            }
        ) {
            backStack.clear()
            backStack.add(Dest.Notes)
        }
    }
    LaunchedEffect(albumAvailable) {
        if (!albumAvailable && backStack.any { it == Dest.Album }) {
            backStack.clear()
            backStack.add(Dest.Notes)
        }
    }

    // 设置 sheet 状态；initialPage 供旧存档恢复直达详情页。
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsInitialPage by rememberSaveable { mutableStateOf<String?>(null) }
    // 旧存档恢复拦截：返回栈含 Settings / SettingsDetail 时截断到
    // 设置目标之前（空则笔记），并打开 sheet 到对应页（Settings
    // 开首页，SettingsDetail 直达该详情页）。
    LaunchedEffect(Unit) {
        val settingsIndex = backStack.indexOfFirst {
            it == Dest.Settings || it is Dest.SettingsDetail
        }
        if (settingsIndex >= 0) {
            val restored = backStack[settingsIndex]
            settingsInitialPage = (restored as? Dest.SettingsDetail)?.page?.name
            while (backStack.size > settingsIndex) {
                backStack.removeAt(backStack.lastIndex)
            }
            if (backStack.isEmpty()) backStack.add(Dest.Notes)
            settingsOpen = true
        }
    }

    var previewOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    val showNavBar = current.isTopLevel() && !previewOpen && !drawerOpen
    val motion = LocalMotionEnabled.current

    // 底栏条目按开关组装，顺序 笔记 / 专注 / 相册。
    val navEntries = remember(focusAvailable, albumAvailable) {
        buildList {
            add(NavBarEntry(Dest.Notes, Icons.Rounded.StickyNote2, R.string.nav_notes))
            if (focusAvailable) {
                add(NavBarEntry(Dest.Focus, Icons.Rounded.Timer, R.string.nav_focus))
            }
            if (albumAvailable) {
                add(NavBarEntry(Dest.Album, Icons.Rounded.Photo, R.string.nav_album))
            }
        }
    }

    fun goBack() {
        if (backStack.size <= 1) return
        val popped = backStack.removeAt(backStack.lastIndex)
        if (popped is Dest.Editor) viewModel.deleteIfBlank(popped.noteId)
    }

    fun openNote(noteId: String) {
        backStack.add(Dest.Editor(noteId))
    }

    // 预测性返回：内容层挂 predictiveBackTransform 做缩放预览；
    // sheet 打开时由 TwoDetentSheet 内部预测返回处理关闭。
    val predictiveBackState = rememberPredictiveBackState()
    PredictiveBackPreview(
        enabled = backStack.size > 1 && !settingsOpen,
        state = predictiveBackState,
        onBack = { goBack() },
    )

    // 页面 contentPadding：safeDrawing 基础上，一级页底部让出
    // 浮动底栏（胶囊 72dp + 底边距 8dp + 间隔 8dp = 88dp）；
    // 相册 / 专注顶部让出悬浮标题栏 64dp（状态栏已含在
    // safeDrawing top 内）。笔记页页眉自理，不加顶部。
    val layoutDirection = LocalLayoutDirection.current
    val safePadding = WindowInsets.safeDrawing.asPaddingValues()
    fun pagePadding(dest: Dest): PaddingValues = PaddingValues(
        start = safePadding.calculateStartPadding(layoutDirection),
        top = safePadding.calculateTopPadding() +
            if (dest == Dest.Album || dest == Dest.Focus) 64.dp else 0.dp,
        end = safePadding.calculateEndPadding(layoutDirection),
        bottom = safePadding.calculateBottomPadding() +
            if (dest.isTopLevel()) 88.dp else 0.dp,
    )

    Box(modifier = Modifier.fillMaxSize().background(tokiPageBackground())) {
        CompositionLocalProvider(
            LocalHazeState provides hazeState,
            LocalBackdropBlur provides true,
        ) {
            // 内容层：唯一 hazeSource，玻璃浮层全部是它的兄弟。
            AnimatedContent(
                targetState = current,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
                    .predictiveBackTransform(predictiveBackState),
                transitionSpec = {
                    if (!motion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val fromIndex = navEntries.indexOfFirst { it.dest == initialState }
                        val toIndex = navEntries.indexOfFirst { it.dest == targetState }
                        when {
                            // 一级页之间：按底栏条目顺序定方向横滑。
                            fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex -> {
                                val direction = if (toIndex > fromIndex) 1 else -1
                                (slideInHorizontally(TokiMotion.tabSwitch()) {
                                    direction * it / 3
                                } + fadeIn(TokiMotion.fade())) togetherWith
                                    (slideOutHorizontally(TokiMotion.tabSwitch()) {
                                        -direction * it / 3
                                    } + fadeOut(TokiMotion.fade()))
                            }
                            // 二级页前进 push。
                            targetState.depth() > initialState.depth() -> {
                                (slideInHorizontally(TokiMotion.push()) { it / 6 } +
                                    fadeIn(TokiMotion.fade())) togetherWith
                                    (slideOutHorizontally(TokiMotion.push()) { -it / 12 } +
                                        fadeOut(TokiMotion.fade()))
                            }
                            // 后退 pop 反向。
                            else -> {
                                (slideInHorizontally(TokiMotion.pop()) { -it / 12 } +
                                    fadeIn(TokiMotion.fade())) togetherWith
                                    (slideOutHorizontally(TokiMotion.pop()) { it / 6 } +
                                        fadeOut(TokiMotion.fade()))
                            }
                        }
                    }
                },
                label = "tokinote-screen",
            ) { dest ->
                val padding = pagePadding(dest)
                when (dest) {
                    Dest.Notes -> TimelineScreen(
                        notes = notes,
                        groups = groups,
                        folders = folders,
                        labels = labels,
                        settings = settings,
                        showAlbumInDrawer = !albumAvailable,
                        contentPadding = padding,
                        onOpenNote = ::openNote,
                        onOpenMedia = { noteId, index ->
                            backStack.add(Dest.MediaViewer(noteId, index))
                        },
                        onOpenFocusStats = { backStack.add(Dest.FocusSummary) },
                        onOpenSettings = {
                            settingsInitialPage = null
                            settingsOpen = true
                        },
                        onArchiveNote = viewModel::archive,
                        onTrashNote = viewModel::trash,
                        onTodoToggle = viewModel::toggleDone,
                        onCreateGroup = viewModel::createGroup,
                        onUpdateGroup = viewModel::updateGroup,
                        onDeleteGroup = viewModel::deleteGroup,
                        onCreateFolder = viewModel::createFolder,
                        onUpdateFolder = viewModel::updateFolder,
                        onDeleteFolder = viewModel::deleteFolder,
                        onUpdateSettings = viewModel::updateSettings,
                        onPreviewVisibilityChange = { previewOpen = it },
                        onDrawerVisibilityChange = { drawerOpen = it },
                    )

                    Dest.Album -> AlbumScreen(
                        notes = notes,
                        contentPadding = padding,
                        onOpenMedia = { noteId, index ->
                            backStack.add(Dest.MediaViewer(noteId, index))
                        },
                    )

                    Dest.Focus -> FocusScreen(
                        state = focusState,
                        contentPadding = padding,
                        onToggle = {
                            if (!focusState.running) requestNotificationPermission()
                            focusViewModel.toggle()
                        },
                        onReset = focusViewModel::reset,
                        onSkip = focusViewModel::skip,
                        onOpenTimerSettings = { backStack.add(Dest.Timer) },
                        onOpenFocusStats = { backStack.add(Dest.FocusSummary) },
                        onScheduleIndefinite = { delayMs ->
                            requestNotificationPermission()
                            focusViewModel.scheduleIndefinite(delayMs)
                        },
                        onEnd = focusViewModel::end,
                        onRecordEnded = { segment ->
                            if (segment.mode == FocusMode.Focus) {
                                viewModel.recordFocusSession(segment.minutes, segment.endedAt)
                            } else {
                                viewModel.recordBreakSession(segment.minutes, segment.endedAt)
                            }
                        },
                    )

                    // 旧设置目标仅在恢复拦截前短暂存在，渲染空页底。
                    Dest.Settings, is Dest.SettingsDetail -> Box(Modifier.fillMaxSize())

                    is Dest.Editor -> {
                        val note = notes.firstOrNull { it.id == dest.noteId }
                        if (note == null) {
                            LaunchedEffect(dest) {
                                if (backStack.lastOrNull() == dest) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        } else {
                            JournalEditorScreen(
                                note = note,
                                labels = labels,
                                showTime = settings.showTime,
                                contentPadding = padding,
                                onBack = { goBack() },
                                onChange = viewModel::updateNote,
                                onDelete = {
                                    viewModel.deleteNote(note.id)
                                    goBack()
                                },
                                onArchive = {
                                    viewModel.archive(note.id)
                                    goBack()
                                },
                                onCreateLabel = viewModel::addLabel,
                                onDeleteLabel = viewModel::deleteLabel,
                                onOpenMedia = { _, index ->
                                    backStack.add(Dest.MediaViewer(note.id, index))
                                },
                            )
                        }
                    }

                    Dest.Calendar -> CalendarScreen(
                        notes = notes,
                        contentPadding = padding,
                        onOpenNote = ::openNote,
                    )

                    Dest.FocusSummary -> FocusSummaryScreen(
                        sessions = sessions,
                        contentPadding = padding,
                        onBack = { goBack() },
                    )

                    Dest.Archive -> ArchiveListScreen(
                        title = stringResource(R.string.archive_title),
                        subtitle = stringResource(R.string.archive_subtitle),
                        notes = notes.filter { it.archived },
                        onBack = { goBack() },
                        onRestore = viewModel::unarchive,
                        onDelete = viewModel::trash,
                        deleteLabel = stringResource(R.string.archive_delete),
                    )

                    Dest.Trash -> ArchiveListScreen(
                        title = stringResource(R.string.trash_title),
                        subtitle = stringResource(R.string.trash_subtitle),
                        notes = notes.filter { it.deletedAt != null },
                        onBack = { goBack() },
                        onRestore = viewModel::restore,
                        onDelete = viewModel::deletePermanently,
                        deleteLabel = stringResource(R.string.archive_delete_forever),
                    )

                    Dest.Timer -> TimerSettingsScreen(
                        settings = settings,
                        contentPadding = padding,
                        onBack = { goBack() },
                        onUpdate = viewModel::updateSettings,
                    )

                    is Dest.MediaViewer -> {
                        val note = notes.firstOrNull { it.id == dest.noteId }
                        if (note == null) {
                            LaunchedEffect(dest) {
                                if (backStack.lastOrNull() == dest) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        } else {
                            MediaViewerScreen(
                                note = note,
                                initialIndex = dest.index,
                                onBack = { goBack() },
                                onOpenNote = { id -> openNote(id) },
                            )
                        }
                    }
                }
            }

            // 顶部标题栏浮层：相册 / 专注一级页由外壳渲染悬浮
            // 玻璃标题栏（标题 = 页名，trailing 头像进设置）；
            // 笔记页保留其 TopSearchBar 作页眉。
            AnimatedVisibility(
                visible = current == Dest.Album || current == Dest.Focus,
                enter = slideInVertically(
                    if (motion) TokiMotion.surfaceEnter() else tween(0),
                ) { -it / 2 } + fadeIn(if (motion) TokiMotion.fade() else tween(0)),
                exit = slideOutVertically(
                    if (motion) TokiMotion.menuExit() else tween(0),
                ) { -it / 2 } + fadeOut(if (motion) TokiMotion.fade() else tween(0)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                ExpressiveTopBar(
                    title = stringResource(
                        if (current == Dest.Album) R.string.nav_album else R.string.nav_focus,
                    ),
                    modifier = Modifier.statusBarsPadding(),
                    trailing = {
                        AvatarButton(
                            avatarEmoji = settings.avatarEmoji,
                            avatarPath = settings.avatarPath,
                            onClick = {
                                settingsInitialPage = null
                                settingsOpen = true
                            },
                        )
                    },
                )
            }

            // 底部胶囊 + 独立新建钮浮层：只在一级页显示，
            // 预览 / 抽屉打开时隐藏。独立圆钮恒为新建笔记，
            // 不再随 tab 换功能。
            AnimatedVisibility(
                visible = showNavBar,
                enter = slideInVertically(
                    if (motion) TokiMotion.surfaceEnter() else tween(0),
                ) { it } + fadeIn(if (motion) TokiMotion.fade() else tween(0)),
                exit = slideOutVertically(
                    if (motion) TokiMotion.menuExit() else tween(0),
                ) { it } + fadeOut(if (motion) TokiMotion.fade() else tween(0)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                FloatingNavBar(
                    current = selectedTab,
                    onSelect = { dest ->
                        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                        backStack[0] = dest
                    },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    glass = chromeGlass,
                    entries = navEntries,
                    action = {
                        NavActionButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.entry_new),
                            onClick = {
                                val note = viewModel.createNote()
                                openNote(note.id)
                            },
                            glass = chromeGlass,
                        )
                    },
                )
            }

            AnimatedVisibility(
                visible = drawerOpen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.fillMaxSize(),
            ) {
                DrawerSystemBarScrim()
            }

            // 设置 sheet 浮层（兄弟层，玻璃采样内容根）。
            if (settingsOpen) {
                SettingsSheet(
                    settings = settings,
                    noteCount = notes.size,
                    dataNoteCount = notes.count { !it.archived && it.deletedAt == null },
                    archiveCount = notes.count { it.archived },
                    trashCount = notes.count { it.deletedAt != null },
                    importedCount = notes.count { note ->
                        groups.any { it.name == "导入" && note.id in it.noteIds }
                    },
                    hazeState = hazeState,
                    onDismiss = { settingsOpen = false },
                    onOpenArchive = { backStack.add(Dest.Archive) },
                    onOpenTrash = { backStack.add(Dest.Trash) },
                    onUpdateSettings = viewModel::updateSettings,
                    onComponentChanged = { componentRevision++ },
                    onImportDocument = viewModel::importDocument,
                    onExportDocx = viewModel::exportDocx,
                    onCloudUpload = viewModel::cloudUpload,
                    onCloudRestore = viewModel::cloudRestore,
                    exportJson = viewModel::exportJson,
                    onClearAll = viewModel::clearAll,
                    initialPage = settingsInitialPage?.let {
                        runCatching { SettingsPage.valueOf(it) }.getOrNull()
                    },
                )
            }
        }
    }

    UpdateAnnouncementHost(channel = settings.updateChannel)
}

@Composable
private fun DrawerSystemBarScrim() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.Black.copy(alpha = 0.42f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(Color.Black.copy(alpha = 0.42f)),
        )
    }
}
