package com.tokinote.app.ui

import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.layout.Row
import com.tokinote.app.ui.notes.NotebookGroupsScreen
import com.tokinote.app.ui.notes.ProfileSheet
import com.tokinote.app.ui.components.GlassIconButton
import com.tokinote.app.ui.settings.SettingsScreen
import com.tokinote.app.ui.settings.AppearanceSettings
import com.tokinote.app.ui.settings.ComponentsSettings
import com.tokinote.app.ui.settings.DataSettings
import com.tokinote.app.ui.settings.AboutScreen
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import com.tokinote.app.ui.notes.CalendarScreen
import com.tokinote.app.ui.notes.JournalEditorScreen
import com.tokinote.app.ui.notes.MediaViewerScreen
import com.tokinote.app.ui.notes.TimelineScreen
import com.tokinote.app.ui.settings.ArchiveListScreen
import com.tokinote.app.ui.settings.UpdateAnnouncementHost
import com.tokinote.app.ui.theme.LocalBackdropBlur
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.tokiChromeGlassModifier
import com.tokinote.app.ui.theme.tokiPageBackground
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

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
    val selectedTab: Dest = when (current) {
        Dest.Timer, Dest.FocusSummary -> Dest.Focus
        Dest.Archive, Dest.Trash, is Dest.SettingsDetail -> Dest.Settings
        Dest.Album, is Dest.Editor, is Dest.MediaViewer -> Dest.Notes
        is Dest.GroupNotes -> Dest.Groups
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
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    var settingsSearch by rememberSaveable { mutableStateOf(false) }
    var previewOpen by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(current == Dest.Settings && settingsSearch) { settingsSearch = false }
    val showNavBar = current.isTopLevel() && !previewOpen && !profileOpen
    val motion = LocalMotionEnabled.current

    val navEntries = remember(focusAvailable) {
        buildList {
            add(NavBarEntry(Dest.Notes, Icons.Rounded.StickyNote2, R.string.nav_notes))
            if (focusAvailable) add(NavBarEntry(Dest.Focus, Icons.Rounded.Timer, R.string.nav_focus))
            add(NavBarEntry(Dest.Groups, Icons.Rounded.Folder, R.string.nav_groups))
            add(NavBarEntry(Dest.Calendar, Icons.Rounded.BarChart, R.string.tab_stats))
            add(NavBarEntry(Dest.Settings, Icons.Rounded.Settings, R.string.nav_settings))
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
        enabled = backStack.size > 1 && !profileOpen,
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
            when (dest) {
                Dest.Focus, Dest.Groups, Dest.Calendar, Dest.Settings, is Dest.SettingsDetail -> 64.dp
                else -> 0.dp
            },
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
                    Dest.Notes, Dest.Album, is Dest.GroupNotes -> TimelineScreen(
                        notes = notes,
                        groups = groups,
                        folders = folders,
                        labels = labels,
                        settings = settings,
                        initiallyShowingAlbum = dest == Dest.Album,
                        groupId = (dest as? Dest.GroupNotes)?.groupId,
                        onBack = if (dest is Dest.GroupNotes) ({ goBack() }) else null,
                        contentPadding = padding,
                        onOpenNote = ::openNote,
                        onOpenMedia = { noteId, index -> backStack.add(Dest.MediaViewer(noteId, index)) },
                        onOpenProfile = { profileOpen = true },
                        onArchiveNote = viewModel::archive,
                        onTrashNote = viewModel::trash,
                        onCreateFolder = viewModel::createFolder,
                        onUpdateFolder = viewModel::updateFolder,
                        onDeleteFolder = viewModel::deleteFolder,
                        onPreviewVisibilityChange = { previewOpen = it },
                    )

                    Dest.Groups -> NotebookGroupsScreen(
                        notes = notes,
                        groups = groups,
                        contentPadding = padding,
                        onOpen = { backStack.add(Dest.GroupNotes(it)) },
                        onCreate = viewModel::createGroup,
                        onUpdate = viewModel::updateGroup,
                        onDelete = viewModel::deleteGroup,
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

                    Dest.Settings -> SettingsScreen(
                        settings = settings,
                        noteCount = notes.size,
                        contentPadding = padding,
                        onOpen = { backStack.add(Dest.SettingsDetail(it)) },
                        searchActive = settingsSearch,
                        onCloseSearch = { settingsSearch = false },
                    )

                    is Dest.SettingsDetail -> when (dest.page) {
                        SettingsPage.Appearance -> AppearanceSettings(
                            settings = settings, contentPadding = padding, onBack = ::goBack,
                            onUpdate = viewModel::updateSettings, showHeader = false,
                        )
                        SettingsPage.Components -> ComponentsSettings(
                            settings = settings, contentPadding = padding, onBack = ::goBack,
                            onUpdate = viewModel::updateSettings,
                            onComponentChanged = { componentRevision++ }, showHeader = false,
                        )
                        SettingsPage.Data -> DataSettings(
                            noteCount = notes.count { !it.archived && it.deletedAt == null },
                            archiveCount = notes.count { it.archived },
                            trashCount = notes.count { it.deletedAt != null },
                            importedCount = notes.count { note ->
                                groups.any { it.name == "导入" && note.id in it.noteIds }
                            },
                            settings = settings,
                            contentPadding = padding,
                            onBack = ::goBack,
                            onOpenArchive = { backStack.add(Dest.Archive) },
                            onOpenTrash = { backStack.add(Dest.Trash) },
                            onImportDocument = viewModel::importDocument,
                            onExportDocx = viewModel::exportDocx,
                            onCloudUpload = viewModel::cloudUpload,
                            onCloudRestore = viewModel::cloudRestore,
                            onUpdateSettings = viewModel::updateSettings,
                            exportJson = viewModel::exportJson,
                            onClearAll = viewModel::clearAll,
                            showHeader = false,
                        )
                        SettingsPage.About -> AboutScreen(
                            settings = settings, onUpdate = viewModel::updateSettings,
                            contentPadding = padding, onBack = ::goBack, showHeader = false,
                        )
                    }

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

            val headerTitle = when (val page = current) {
                Dest.Focus -> R.string.nav_focus
                Dest.Groups -> R.string.nav_groups
                Dest.Calendar -> R.string.tab_stats
                Dest.Settings -> R.string.nav_settings
                is Dest.SettingsDetail -> when (page.page) {
                    SettingsPage.Appearance -> R.string.settings_appearance
                    SettingsPage.Components -> R.string.settings_components
                    SettingsPage.Data -> R.string.settings_data
                    SettingsPage.About -> R.string.settings_about
                }
                else -> null
            }
            if (headerTitle != null) {
                ExpressiveTopBar(
                    title = stringResource(headerTitle),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    onBack = if (current is Dest.SettingsDetail) ({ goBack() }) else null,
                    trailing = {
                        Row {
                            if (current == Dest.Settings) {
                                GlassIconButton(
                                    icon = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search_settings),
                                    onClick = { settingsSearch = !settingsSearch },
                                )
                            }
                            AvatarButton(
                                avatarEmoji = settings.avatarEmoji,
                                avatarPath = settings.avatarPath,
                                onClick = { profileOpen = true },
                            )
                        }
                    },
                )
            }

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
                    action = if (selectedTab == Dest.Notes) {
                        {
                            NavActionButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.entry_new),
                                onClick = { openNote(viewModel.createNote().id) },
                                glass = chromeGlass,
                            )
                        }
                    } else null,
                )
            }

            if (profileOpen) {
                ProfileSheet(
                    settings = settings,
                    onUpdate = viewModel::updateSettings,
                    onDismiss = { profileOpen = false },
                )
            }
        }
    }

    UpdateAnnouncementHost(channel = settings.updateChannel)
}
