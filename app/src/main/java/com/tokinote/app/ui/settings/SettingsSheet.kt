package com.tokinote.app.ui.settings

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.AppSettings
import com.tokinote.app.ui.LocalMotionEnabled
import com.tokinote.app.ui.SettingsPage
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.components.AvatarButton
import com.tokinote.app.ui.components.GlassIconButton
import com.tokinote.app.ui.components.TokiTwoDetentSheet
import com.tokinote.app.ui.notes.ProfileSheet
import com.tokinote.app.ui.theme.TokiDarkSheetTheme
import com.tokinote.app.ui.theme.tokiSheetGlassModifier
import dev.chrisbanes.haze.HazeState

/**
 * 设置两档面板宿主（设计重构第二阶段）：设置不再是页面导航，
 * 改为 TokiTwoDetentSheet（默认 2/3 屏高、上滑撑满）+ 黑底
 * 低模糊玻璃 + TokiDarkSheetTheme 恒深色内容。内部导航：
 * 首页 / Appearance / Components / Data / About，复用现有
 * SettingsScreen 与四个详情 composable（contentPadding 传 0、
 * showHeader=false，sheet 自绘头部：标题 + 关闭/返回圆钮，
 * 长按标签在下方）。宽屏本轮不做 master-detail 双栏，单列。
 *
 * 首页顶部个人资料卡点按打开现有 ProfileSheet 编辑（功能保留）；
 * 设置搜索入口在 sheet 头部（搜索圆钮展开 SettingsScreen 的
 * searchActive 过滤条目）。Data 页归档/回收站入口先关 sheet
 * 再回调外壳 push 对应页面。
 *
 * 须渲染在内容 hazeSource 根的兄弟浮层（玻璃采样内容根）。
 */
@Composable
fun SettingsSheet(
    settings: AppSettings,
    noteCount: Int,
    dataNoteCount: Int,
    archiveCount: Int,
    trashCount: Int,
    importedCount: Int,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onComponentChanged: () -> Unit,
    onImportDocument: suspend (Uri) -> Boolean,
    onExportDocx: (Uri) -> Boolean,
    onCloudUpload: () -> Boolean,
    onCloudRestore: () -> Boolean,
    exportJson: () -> String,
    onClearAll: () -> Unit,
    // 旧存档恢复拦截时直达的详情页；null 为首页。
    initialPage: SettingsPage? = null,
) {
    var page by rememberSaveable { mutableStateOf(initialPage) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    val motion = LocalMotionEnabled.current

    TokiTwoDetentSheet(
        onDismiss = onDismiss,
        background = tokiSheetGlassModifier(hazeState),
    ) {
        TokiDarkSheetTheme {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // sheet 头：返回/关闭圆钮 + 标题；首页右侧搜索圆钮。
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (page == null) {
                        GlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            onClick = onDismiss,
                            size = 48.dp,
                        )
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = { page = null },
                            size = 48.dp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(
                            when (page) {
                                null -> R.string.nav_settings
                                SettingsPage.Appearance -> R.string.settings_appearance
                                SettingsPage.Components -> R.string.settings_components
                                SettingsPage.Data -> R.string.settings_data
                                SettingsPage.About -> R.string.settings_about
                            },
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (page == null) {
                        GlassIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "搜索设置",
                            onClick = { searchActive = !searchActive },
                            size = 48.dp,
                        )
                    }
                }
                AnimatedContent(
                    targetState = page,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    transitionSpec = {
                        if (!motion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else if (targetState != null) {
                            // 首页进详情：push 横滑 + 淡入。
                            (slideInHorizontally(TokiMotion.push()) { it / 6 } +
                                fadeIn(TokiMotion.fade())) togetherWith
                                (slideOutHorizontally(TokiMotion.push()) { -it / 12 } +
                                    fadeOut(TokiMotion.fade()))
                        } else {
                            // 详情回首页：pop 反向。
                            (slideInHorizontally(TokiMotion.pop()) { -it / 12 } +
                                fadeIn(TokiMotion.fade())) togetherWith
                                (slideOutHorizontally(TokiMotion.pop()) { it / 6 } +
                                    fadeOut(TokiMotion.fade()))
                        }
                    },
                    label = "settings-sheet-page",
                ) { currentPage ->
                    when (currentPage) {
                        null -> Column(modifier = Modifier.fillMaxSize()) {
                            ProfileCard(
                                settings = settings,
                                onClick = { profileOpen = true },
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsScreen(
                                    settings = settings,
                                    noteCount = noteCount,
                                    contentPadding = PaddingValues(0.dp),
                                    onOpen = { page = it },
                                    searchActive = searchActive,
                                    onCloseSearch = { searchActive = false },
                                )
                            }
                        }

                        SettingsPage.Appearance -> AppearanceSettings(
                            settings = settings,
                            contentPadding = PaddingValues(0.dp),
                            onBack = { page = null },
                            onUpdate = onUpdateSettings,
                            showHeader = false,
                        )

                        SettingsPage.Components -> ComponentsSettings(
                            settings = settings,
                            contentPadding = PaddingValues(0.dp),
                            onBack = { page = null },
                            onUpdate = onUpdateSettings,
                            onComponentChanged = onComponentChanged,
                            showHeader = false,
                        )

                        SettingsPage.Data -> DataSettings(
                            noteCount = dataNoteCount,
                            archiveCount = archiveCount,
                            trashCount = trashCount,
                            importedCount = importedCount,
                            settings = settings,
                            contentPadding = PaddingValues(0.dp),
                            onBack = { page = null },
                            onOpenArchive = {
                                onDismiss()
                                onOpenArchive()
                            },
                            onOpenTrash = {
                                onDismiss()
                                onOpenTrash()
                            },
                            onImportDocument = onImportDocument,
                            onExportDocx = onExportDocx,
                            onCloudUpload = onCloudUpload,
                            onCloudRestore = onCloudRestore,
                            onUpdateSettings = onUpdateSettings,
                            exportJson = exportJson,
                            onClearAll = onClearAll,
                            showHeader = false,
                        )

                        SettingsPage.About -> AboutScreen(
                            settings = settings,
                            onUpdate = onUpdateSettings,
                            contentPadding = PaddingValues(0.dp),
                            onBack = { page = null },
                            showHeader = false,
                        )
                    }
                }
            }
        }
    }

    // 个人资料编辑保留现有 ProfileSheet（自带 ModalBottomSheet，
    // 渲染在 sheet 之外、沿用应用主题）。
    if (profileOpen) {
        ProfileSheet(
            settings = settings,
            onUpdate = onUpdateSettings,
            onDismiss = { profileOpen = false },
        )
    }
}

/** 首页顶部个人资料卡：头像 + 名称 + 邮箱，点按打开 ProfileSheet 编辑。 */
@Composable
private fun ProfileCard(
    settings: AppSettings,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarButton(
            avatarEmoji = settings.avatarEmoji,
            avatarPath = settings.avatarPath,
            onClick = onClick,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = settings.userName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = settings.userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}
