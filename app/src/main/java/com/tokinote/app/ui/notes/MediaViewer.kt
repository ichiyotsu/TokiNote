package com.tokinote.app.ui.notes

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.Note
import com.tokinote.app.data.formatFileSize
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.components.GlassIconButton
import com.tokinote.app.ui.components.TokiDialog
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private val infoFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", Locale.CHINA)

/**
 * 相册查看器：双指/双击缩放，底部悬浮工具栏支持保存、回到原笔记和查看信息。
 *
 * 设计重构第三阶段：图片层挂本页自己的 hazeSource，顶栏
 * 关闭钮 / 页码胶囊 / 底部工具栏是它的兄弟浮层，玻璃统一
 * 配方（32dp 模糊 + 黑 veil 45%）采样图片本身；图标与
 * 文字恒白，深浅模式都压在黑玻璃上可读。信息弹窗走
 * TokiDialog。
 */
@Composable
fun MediaViewerScreen(
    note: Note,
    initialIndex: Int,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val context = LocalContext.current
    val paths = note.media
    if (paths.isEmpty()) {
        onBack()
        return
    }
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, paths.lastIndex)) {
        paths.size
    }
    val currentPath = paths[pagerState.currentPage.coerceIn(0, paths.lastIndex)]
    val downloadedMessage = stringResource(R.string.album_downloaded)
    val failedMessage = stringResource(R.string.update_failed)
    var showInfo by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message) {
        if (message != null) {
            delay(2000)
            message = null
        }
    }

    val hazeState = rememberHazeState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                ZoomableImage(path = paths[page])
            }
        }

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onBack,
                    tint = Color.White,
                    // veil 色相覆盖为黑，强度仍统一配方 45%。
                    containerColor = Color.Black,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    TokiScrollChipBackdrop(
                        shape = CircleShape,
                        modifier = Modifier.matchParentSize(),
                        overrideColor = Color.Black,
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${paths.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
                    .clip(CircleShape),
            ) {
                TokiScrollChipBackdrop(
                    shape = CircleShape,
                    modifier = Modifier.matchParentSize(),
                    overrideColor = Color.Black,
                )
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerAction(Icons.Filled.Download, stringResource(R.string.album_download_short)) {
                        val saved = saveToGallery(context, currentPath)
                        message = if (saved) downloadedMessage else failedMessage
                    }
                    ViewerAction(Icons.Filled.OpenInNew, stringResource(R.string.album_locate_short)) {
                        onOpenNote(note.id)
                    }
                    ViewerAction(Icons.Filled.Info, stringResource(R.string.album_info_short)) {
                        showInfo = true
                    }
                }
            }

            AnimatedVisibility(
                visible = message != null,
                enter = fadeIn(TokiMotion.fade()),
                exit = fadeOut(TokiMotion.exitTween()),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Surface(shape = CircleShape, color = Color(0xCC000000)) {
                    Text(
                        text = message.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    if (showInfo) {
        val file = File(currentPath)
        TokiDialog(
            title = stringResource(R.string.album_info),
            hazeState = hazeState,
            icon = Icons.Filled.Info,
            confirmText = stringResource(R.string.action_done),
            onConfirm = { showInfo = false },
            dismissText = null,
            onDismiss = { showInfo = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoRow(stringResource(R.string.album_info_size), formatFileSize(file.length()))
                InfoRow(
                    stringResource(R.string.album_info_time),
                    Instant.ofEpochMilli(file.lastModified()).atZone(ZoneId.systemDefault())
                        .format(infoFormatter),
                )
                InfoRow(stringResource(R.string.album_info_path), file.absolutePath)
            }
        }
    }
}

@Composable
private fun ZoomableImage(path: String) {
    val image = rememberImage(path)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    offset = if (scale > 1f) offset + pan else Offset.Zero
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            val maxX = (viewSize.width * (scale - 1f)) / 2f
            val maxY = (viewSize.height * (scale - 1f)) / 2f
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x.coerceIn(-max(maxX, 0f), max(maxX, 0f))
                        translationY = offset.y.coerceIn(-max(maxY, 0f), max(maxY, 0f))
                    },
            )
        }
    }
}

@Composable
private fun ViewerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .pressScale(interaction)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 把图片写进系统相册（Pictures/TokiNote）。 */
fun saveToGallery(context: Context, path: String): Boolean = runCatching {
    val source = File(path)
    if (!source.exists()) return false
    val name = "TokiNote_${System.currentTimeMillis()}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TokiNote")
        }
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: return false
    context.contentResolver.openOutputStream(uri)?.use { output ->
        source.inputStream().use { input -> input.copyTo(output) }
    }
    true
}.getOrDefault(false)

