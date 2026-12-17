package com.tokinote.app.ui.notes

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.TokiBlurCapability
import com.tokinote.app.ui.theme.tokiChromeGlass
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.data.AppSettings
import com.tokinote.app.data.Attachments
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.theme.LocalChipShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Google 账户弹窗式个人资料：用户卡片（头像 / 名称 / 邮箱，可展开编辑）、
 * 两张功能卡、底部存储占用卡。设置 sheet 的资料卡点按打开
 * 本组件（自带 ModalBottomSheet 实色容器，见 SheetContainer）。
 * 卡面 surfaceContainer、分隔线从文字左缘起，与分组列表同
 * 一语言；展开 / 箭头走 Motion 新 token。
 */
@Composable
fun ProfileSheet(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = TokiMotion.smallControl(),
        label = "profileArrow",
    )
    val avatarImage = settings.avatarPath.takeIf { it.isNotBlank() }?.let { rememberImage(it) }

    val storageSize by produceState(initialValue = 0L) {
        value = withContext(Dispatchers.IO) {
            val apkBytes = runCatching {
                val info = context.applicationInfo
                (listOfNotNull(info.sourceDir) + (info.splitSourceDirs?.toList() ?: emptyList()))
                    .sumOf { File(it).length() }
            }.getOrDefault(0L)
            apkBytes + listOf(context.filesDir, context.cacheDir, context.noBackupFilesDir)
                .sumOf { dirSize(it) }
        }
    }
    val storageProgress by animateFloatAsState(
        targetValue = (storageSize / (512f * 1024f * 1024f)).coerceIn(0.01f, 1f),
        animationSpec = TokiMotion.fade(700),
        label = "storageProgress",
    )

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    Attachments.copyImage(context, uri)
                }
                if (path != null) {
                    onUpdate { it.copy(avatarPath = path) }
                }
            }
        }
    }

    ProfileGlassPanel(onDismiss = onDismiss) { dismiss ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = dismiss,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        UserCard(
            settings = settings,
            avatarImage = avatarImage,
            expanded = expanded,
            arrowRotation = arrowRotation,
            onToggle = { expanded = !expanded },
            onPickAvatar = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onUpdate = onUpdate,
        )

        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Toast.makeText(
                                context,
                                R.string.feature_not_supported,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ManageAccounts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.profile_manage_account),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp, end = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Toast.makeText(
                                context,
                                R.string.feature_not_supported,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp, end = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        R.string.storage_settings_failed,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.profile_storage_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(
                                R.string.profile_storage_used,
                                formatSize(storageSize),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { storageProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun UserCard(
    settings: AppSettings,
    avatarImage: androidx.compose.ui.graphics.ImageBitmap?,
    expanded: Boolean,
    arrowRotation: Float,
    onToggle: () -> Unit,
    onPickAvatar: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(LocalChipShape.current)
                    .clickable(onClick = onToggle)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarImage != null) {
                            Image(
                                bitmap = avatarImage,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else if (settings.avatarEmoji.isNotBlank() && settings.avatarEmoji != "🌿") {
                            Text(text = settings.avatarEmoji, fontSize = 26.sp)
                        } else {
                            Icon(
                                Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(30.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.profile_edit_avatar),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.userName.ifBlank { stringResource(R.string.profile_anonymous) },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (settings.userEmail.isNotBlank()) {
                        Text(
                            text = settings.userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.profile_collapse else R.string.profile_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = arrowRotation },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = TokiMotion.standard(),
                ) + fadeIn(TokiMotion.fade()),
                exit = shrinkVertically(
                    animationSpec = TokiMotion.menuExit(),
                ) + fadeOut(TokiMotion.exitTween()),
            ) {
                Column(modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp)) {
                    OutlinedTextField(
                        value = settings.userName,
                        onValueChange = { value -> onUpdate { it.copy(userName = value) } },
                        singleLine = true,
                        label = { Text(stringResource(R.string.profile_name)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = settings.userEmail,
                        onValueChange = { value -> onUpdate { it.copy(userEmail = value) } },
                        singleLine = true,
                        label = { Text(stringResource(R.string.profile_email)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.profile_live_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

/** A profile overlay in the activity's chrome layer, not a separate dialog window. */
@Composable
private fun ProfileGlassPanel(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    val dismiss: () -> Unit = { state.targetState = false }
    LaunchedEffect(state.isIdle, state.currentState, state.targetState) {
        if (state.isIdle && !state.currentState && !state.targetState) onDismiss()
    }
    BackHandler(onBack = dismiss)
    val interactions = remember { MutableInteractionSource() }
    val haze = LocalHazeState.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(36.dp)
    val title = stringResource(R.string.profile_title)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(TokiMotion.fade()),
            exit = fadeOut(TokiMotion.exitTween()),
        ) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f))
                    .clickable(interactionSource = interactions, indication = null, onClick = dismiss),
            )
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val availableHeight = maxHeight
            AnimatedVisibility(
                visibleState = state,
                enter = slideInVertically(TokiMotion.surfaceEnter()) { it },
                exit = slideOutVertically(TokiMotion.exitTween()) { it },
            ) {
                Column(
                    Modifier.widthIn(max = 600.dp).fillMaxWidth()
                        .heightIn(max = availableHeight)
                        .semantics { paneTitle = title }
                        .clip(shape)
                        .then(
                            if (haze != null && TokiBlurCapability.canSampleInWindow) {
                                Modifier.tokiChromeGlass(haze, veilAlpha = 0.28f)
                            } else {
                                Modifier.background(colors.surfaceContainerHigh)
                            },
                        )
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.48f), shape)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 20.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(32.dp, 4.dp)
                                .background(colors.onSurfaceVariant.copy(alpha = 0.35f), CircleShape),
                        )
                    }
                    content(dismiss)
                }
            }
        }
    }
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.CHINA, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.CHINA, "%.1f MB", mb)
    return String.format(Locale.CHINA, "%.2f GB", mb / 1024.0)
}
