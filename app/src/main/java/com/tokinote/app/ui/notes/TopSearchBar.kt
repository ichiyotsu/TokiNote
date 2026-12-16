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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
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


enum class HomeViewMode { List, Grid }

/** Notes/album search, with optional back navigation for a group and a My profile entry. */
@Composable
fun TopSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    viewMode: HomeViewMode,
    onToggleView: () -> Unit,
    avatarEmoji: String,
    avatarPath: String = "",
    onBack: (() -> Unit)? = null,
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
        if (onBack != null) {
            TopActionButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tooltip = stringResource(R.string.action_back),
                onClick = onBack,
            )
        }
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
                run {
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
