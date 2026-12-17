package com.tokinote.app.ui.notes

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokinote.app.ui.theme.tokiSheetGlass
import dev.chrisbanes.haze.HazeState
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
import com.tokinote.app.R
import com.tokinote.app.ui.components.AvatarButton
import com.tokinote.app.ui.components.TokiLongPressLabel
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop


enum class HomeViewMode { List, Grid }

/** Notes/album search, with optional back navigation for a group and a My profile entry. */
@Composable
fun TopSearchBar(
    onOpenSearch: () -> Unit,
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
                Row(
                    modifier = Modifier.weight(1f).height(56.dp).clickable(
                        role = Role.Button, onClick = onOpenSearch,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.search_tokinote),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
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


internal data class TimelineSearchResult(val key: String, val title: String, val excerpt: String, val open: () -> Unit)

@Composable
internal fun TimelineSearchOverlay(
    query: String,
    results: List<TimelineSearchResult>,
    hazeState: HazeState,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    // Sample the timeline in the activity; accept keyboard insets only in the dialog.
    Box(Modifier.fillMaxSize().tokiSheetGlass(hazeState))
    Dialog(onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window
                ?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(focus) {
            withFrameNanos { }
            focus.requestFocus()
            keyboard?.show()
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(stringResource(R.string.note_search_heading),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium)
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, stringResource(R.string.close_search))
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (query.isNotBlank() && results.isEmpty()) {
                    item {
                        Text(stringResource(R.string.note_search_empty), Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                items(results, key = { it.key }) { result ->
                    Surface(onClick = { keyboard?.hide(); onClose(); result.open() },
                        shape = CircleShape, modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                            Text(result.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (result.excerpt.isNotBlank()) {
                                Text(result.excerpt, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(start = 16.dp, end = 4.dp).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                BasicTextField(value = query, onValueChange = onQueryChange, singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) Text(stringResource(R.string.search_tokinote),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) IconButton(onClick = { onQueryChange(""); focus.requestFocus(); keyboard?.show() }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.note_search_clear))
                }
            }
        }
    }
}
