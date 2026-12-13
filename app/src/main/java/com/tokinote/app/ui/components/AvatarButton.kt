package com.tokinote.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 56dp 圆形头像按钮：一级页标题栏右侧的设置入口（点按开设置
 * sheet）。有 avatarPath 显示图片（解码方式照抄 TopSearchBar /
 * ProfileSheet 的 rememberImage：IO 线程、inSampleSize=2），
 * 否则显示 emoji。玻璃底走标题 chip 同款 TokiScrollChipBackdrop
 * （chrome 玻璃 + 1dp 描边，matchParentSize 兄弟层，内容行撑
 * 尺寸），须位于内容 hazeSource 根的兄弟浮层。长按标签「设置」
 * 在下方，pressScale 按压反馈。
 */
@Composable
fun AvatarButton(
    avatarEmoji: String,
    avatarPath: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val image = avatarPath.takeIf { it.isNotBlank() }?.let { rememberAvatarImage(it) }
    TokiLongPressLabel(stringResource(R.string.nav_settings), modifier, below = true) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                ) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiScrollChipBackdrop(
                shape = CircleShape,
                modifier = Modifier.matchParentSize(),
            )
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = stringResource(R.string.nav_settings),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = avatarEmoji.ifBlank { "🌿" },
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** 头像图片解码：与笔记页 rememberImage 同机制，组件层自带一份免跨包依赖。 */
@Composable
private fun rememberAvatarImage(path: String): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(path, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return image
}
