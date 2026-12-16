package com.tokinote.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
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
    TokiLongPressLabel(stringResource(R.string.profile_title), modifier, below = true) {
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
                    contentDescription = stringResource(R.string.profile_title),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (avatarEmoji.isNotBlank() && avatarEmoji != "🌿") {
                Text(
                    text = avatarEmoji,
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = stringResource(R.string.profile_title),
                    modifier = Modifier.size(size * 0.46f),
                    tint = MaterialTheme.colorScheme.onSurface,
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
