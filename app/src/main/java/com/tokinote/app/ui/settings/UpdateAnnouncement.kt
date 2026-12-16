package com.tokinote.app.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.ReleaseInfo
import com.tokinote.app.data.UpdateChecker
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 每次进入应用时检查 GitHub 上的 Android 正式版（或用户选中的 Beta 通道）。
 * 断网或请求失败时不提示。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAnnouncementHost(channel: String) {
    val context = LocalContext.current
    // Deliberately independent of the dialog composition: "下次一定" downloads
    // in the background after the sheet is dismissed.
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    var info by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        val current = currentVersion(context)
        // 测试版守卫：Test 构建的 versionName 是纯 6 位数字（如
        // 261201），不做自动更新检查、不弹更新公告。正式版核心
        // 版本（如 0.3.9）本就低于 261201 不会误报，这里是双保险；
        // 手动检查入口仍在设置 About 页，不受影响。
        if (isTestBuildVersion(current)) return@LaunchedEffect
        val latest = withContext(Dispatchers.IO) {
            runCatching { UpdateChecker.latest(channel, context.packageName.startsWith("com.tokinote.test")) }.getOrNull()
        }
        if (latest != null && UpdateChecker.isNewer(latest.version, current)) {
            info = latest
        }
    }

    val currentInfo = info ?: return
    val current = currentVersion(context)

    fun download() {
        val url = currentInfo.apkUrl ?: run {
            errorRes = R.string.update_no_apk
            return
        }
        downloading = true
        progress = 0
        errorRes = null
        scope.launch {
            val destination = File(context.cacheDir, "tokinote-${currentInfo.tag}.apk")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    UpdateChecker.download(url, destination) { progress = it }
                }.getOrDefault(false)
            }
            downloading = false
            when {
                !ok -> errorRes = R.string.update_failed
                !ApkInstaller.canInstall(context) -> {
                    ApkInstaller.openPermissionSettings(context)
                    Toast.makeText(context, R.string.update_permission, Toast.LENGTH_LONG).show()
                }

                ApkInstaller.install(context, destination) -> info = null
                else -> errorRes = R.string.update_failed
            }
        }
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = { if (!downloading) info = null },
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.update_announcement),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.update_title, currentInfo.version),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.update_current, current),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (currentInfo.notes.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 168.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                                    RoundedCornerShape(16.dp),
                                )
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = cleanReleaseNotes(currentInfo.notes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (downloading) {
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.update_downloading, progress),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    errorRes?.let { res ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(res),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            enabled = !downloading,
                            onClick = { info = null },
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            enabled = !downloading && currentInfo.apkUrl != null,
                            onClick = { download() },
                            shape = MaterialTheme.shapes.extraLarge,
                        ) {
                            Text(stringResource(R.string.update_download))
                        }
                    }
        }
    }
}

/** 纯 6 位数字 versionName（如 261201）即 Test 构建。 */
private fun isTestBuildVersion(versionName: String): Boolean =
    versionName.length == 6 && versionName.all { it.isDigit() }

private fun currentVersion(context: android.content.Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull() ?: "0.0.0"
