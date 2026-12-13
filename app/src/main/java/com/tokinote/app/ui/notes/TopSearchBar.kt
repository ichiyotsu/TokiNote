package com.tokinote.app.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.ui.components.AvatarButton
import com.tokinote.app.ui.components.TokiLongPressLabel
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop

enum class HomeTab { Notes, Album, Stats }

enum class HomeViewMode { List, Grid }

/**
 * 笔记页页眉（设计重构第三阶段）：分离式玻璃件一排——左侧
 * 56dp 玻璃圆菜单钮、中间玻璃搜索胶囊、右侧 56dp 头像钮
 * （AvatarButton，点按进设置 sheet），与相册 / 专注的悬浮
 * 标题栏同一语言。玻璃统一配方 32dp 模糊 + 45% veil，恒带
 * 磨砂、不随滚动淡入淡出。
 *
 * 树位置：本组件位于 TimelineScreen 内容 hazeSource 盒之外、
 * 与内容同级的兄弟浮层，玻璃采样本页 hazeState（由
 * TimelineScreen 以 LocalHazeState 提供），不被防递归抑制。
 * 视图 / 排序是搜索胶囊内的普通图标钮（不再各占一个玻璃
 * 圆，窄屏下搜索框才有宽度），长按标签在下方。
 */
@Composable
fun TopSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    viewMode: HomeViewMode,
    onToggleView: () -> Unit,
    sortAscending: Boolean,
    onToggleSort: () -> Unit,
    avatarEmoji: String,
    avatarPath: String = "",
    showViewSort: Boolean,
    onMenu: () -> Unit,
    onAvatar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopActionButton(
            icon = Icons.Filled.Menu,
            contentDescription = stringResource(R.string.drawer_open),
            tooltip = stringResource(R.string.tooltip_navigation),
            onClick = onMenu,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            // 玻璃层 matchParentSize 兄弟层，内容行是唯一
            // 撑尺寸的子项（fillMaxSize 会把胶囊撑爆）。
            TokiScrollChipBackdrop(
                shape = CircleShape,
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_tokinote),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    },
                )
                if (query.isNotEmpty()) {
                    SearchBarIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close_search),
                        tooltip = stringResource(R.string.close_search),
                        onClick = { onQueryChange("") },
                    )
                }
                if (showViewSort) {
                    SearchBarIconButton(
                        icon = if (viewMode == HomeViewMode.Grid) {
                            Icons.Filled.ViewAgenda
                        } else {
                            Icons.Filled.GridView
                        },
                        contentDescription = stringResource(
                            if (viewMode == HomeViewMode.Grid) {
                                R.string.view_list
                            } else {
                                R.string.view_grid
                            },
                        ),
                        tooltip = stringResource(R.string.tooltip_view_mode),
                        onClick = onToggleView,
                    )
                    SearchBarIconButton(
                        icon = Icons.Filled.SwapVert,
                        contentDescription = stringResource(
                            if (sortAscending) R.string.sort_descending else R.string.sort_ascending,
                        ),
                        tooltip = stringResource(R.string.tooltip_sort),
                        onClick = onToggleSort,
                    )
                }
            }
        }
        AvatarButton(
            avatarEmoji = avatarEmoji,
            avatarPath = avatarPath,
            onClick = onAvatar,
        )
    }
}

/** 搜索胶囊内的图标钮：无独立玻璃底，长按标签在下方。 */
@Composable
private fun SearchBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    tooltip: String,
    onClick: () -> Unit,
) {
    TokiLongPressLabel(tooltip, below = true) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
