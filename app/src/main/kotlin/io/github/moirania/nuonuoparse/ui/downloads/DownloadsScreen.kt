/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.downloads

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yunx.app.data.db.DownloadTaskEntity
import com.yunx.app.data.download.DownloadStats
import com.yunx.app.ui.viewmodel.DownloadViewModel
import io.github.moirania.nuonuoparse.ui.components.ActionIconButton
import io.github.moirania.nuonuoparse.ui.components.formatDuration
import io.github.moirania.nuonuoparse.ui.components.formatSize
import io.github.moirania.nuonuoparse.ui.components.formatSpeed
import io.github.moirania.nuonuoparse.ui.components.InAppImageDialog
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import io.github.moirania.nuonuoparse.util.CaptionCleaner
import io.github.moirania.nuonuoparse.util.DownloadFileOpener
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DownloadsScreen(viewModel: DownloadViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val scrollBehavior = MiuixScrollBehavior()
    var showClearConfirm by remember { mutableStateOf(false) }

    val activeCount = tasks.count {
        it.status == DownloadTaskEntity.STATUS_DOWNLOADING ||
            it.status == DownloadTaskEntity.STATUS_PENDING ||
            it.status == DownloadTaskEntity.STATUS_PAUSED
    }
    val completedCount = tasks.count { it.status == DownloadTaskEntity.STATUS_COMPLETED }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        TopAppBar(
            title = "下载",
            largeTitle = "下载",
            subtitle = if (tasks.isEmpty()) "下载任务会出现在这里" else "进行中 $activeCount · 已完成 $completedCount",
            scrollBehavior = scrollBehavior,
            actions = {
                if (tasks.isNotEmpty()) {
                    val ctx = LocalContext.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Pause,
                            contentDescription = "全部暂停",
                            tint = MiuixTheme.colorScheme.onSurface,
                            onClick = {
                                viewModel.pauseAll()
                                Toast.makeText(ctx, "已全部暂停下载任务", Toast.LENGTH_SHORT).show()
                            },
                        )
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Play,
                            contentDescription = "全部继续",
                            tint = MiuixTheme.colorScheme.onSurface,
                            onClick = {
                                viewModel.resumeAll()
                                Toast.makeText(ctx, "已继续全部可下载任务", Toast.LENGTH_SHORT).show()
                            },
                        )
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Delete,
                            contentDescription = "清空下载列表",
                            tint = MiuixTheme.colorScheme.error,
                            onClick = { showClearConfirm = true },
                        )
                    }
                }
            },
        )

        if (tasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(22.dp),
                ) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Download),
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.CenterHorizontally),
                        tint = MiuixTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "还没有下载任务",
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "去「解析」页粘贴一个链接，解析完点下载，进度就会出现在这里。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "下载的文件统一保存在 /storage/emulated/0/Download/糯糯/ 里。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                item { SmallTitle(text = "任务列表") }
                items(tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        stats = stats[task.id],
                        onPause = { viewModel.pause(task.id) },
                        onResume = { viewModel.resume(task.id) },
                        onRemove = { viewModel.remove(task.id) },
                        onRedownload = { viewModel.redownload(task) },
                        modifier = Modifier.animateItem(fadeInSpec = tween(220), fadeOutSpec = tween(180)),
                    )
                }
            }
        }
    }

    OverlayDialog(
        show = showClearConfirm,
        title = "清空下载列表",
        summary = "只会移除列表里的任务记录，已经下载好的文件不会被删除。正在下载的任务会被停止。",
        onDismissRequest = { showClearConfirm = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { showClearConfirm = false },
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    viewModel.removeAll(deleteLocal = false)
                    showClearConfirm = false
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("清空", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: DownloadTaskEntity,
    stats: DownloadStats?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    onRedownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isCompleted = task.status == DownloadTaskEntity.STATUS_COMPLETED
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    fun openDirectly() {
        if (!isCompleted) return
        if (DownloadFileOpener.isImage(task.fileName)) {
            scope.launch {
                val bmp = DownloadFileOpener.decodeImageBitmap(context, task)
                if (bmp != null) {
                    previewBitmap = bmp.asImageBitmap()
                } else {
                    DownloadFileOpener.openWithExternalApp(context, task)?.let { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        } else {
            DownloadFileOpener.openWithExternalApp(context, task)?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(if (isCompleted) Modifier.clickable { openDirectly() } else Modifier)
            .animateContentSize(),
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = CaptionCleaner.cleanFileName(task.fileName).ifBlank { task.fileName.ifBlank { "未命名文件" } },
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = statusLine(task, stats),
                    style = MiuixTheme.textStyles.footnote1,
                    color = when (task.status) {
                        DownloadTaskEntity.STATUS_FAILED -> MiuixTheme.colorScheme.error
                        DownloadTaskEntity.STATUS_COMPLETED -> MiuixTheme.colorScheme.primary
                        else -> MiuixTheme.colorScheme.onSurfaceSecondary
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                when (task.status) {
                    DownloadTaskEntity.STATUS_DOWNLOADING,
                    DownloadTaskEntity.STATUS_PENDING,
                    -> ActionIconButton(
                        symbol = MiuixIcons.Symbol.Pause,
                        contentDescription = "暂停",
                        size = 38.dp,
                        iconSize = 20.dp,
                        tint = MiuixTheme.colorScheme.primary,
                        onClick = onPause,
                    )

                    DownloadTaskEntity.STATUS_PAUSED,
                    DownloadTaskEntity.STATUS_FAILED,
                    -> ActionIconButton(
                        symbol = MiuixIcons.Symbol.Play,
                        contentDescription = "继续",
                        size = 38.dp,
                        iconSize = 20.dp,
                        tint = MiuixTheme.colorScheme.primary,
                        onClick = onResume,
                    )

                    DownloadTaskEntity.STATUS_COMPLETED -> ActionIconButton(
                        symbol = MiuixIcons.Symbol.Refresh,
                        contentDescription = "重新下载",
                        size = 38.dp,
                        iconSize = 20.dp,
                        tint = MiuixTheme.colorScheme.primary,
                        onClick = onRedownload,
                    )
                }
                ActionIconButton(
                    symbol = MiuixIcons.Symbol.Delete,
                    contentDescription = "删除任务",
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    onClick = onRemove,
                )
            }
        }

        val active = task.status == DownloadTaskEntity.STATUS_DOWNLOADING ||
            task.status == DownloadTaskEntity.STATUS_PAUSED ||
            task.status == DownloadTaskEntity.STATUS_PENDING
        AnimatedVisibility(
            visible = active,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
        ) {
            Column {
                val progress = if (task.totalSize > 0L) {
                    (task.downloadedSize.toFloat() / task.totalSize.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (isCompleted) {
            Spacer(Modifier.height(10.dp))
            HighlightedFolderHint()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = if (DownloadFileOpener.isImage(task.fileName)) "软件内看图片" else "打开文件",
                    onClick = { openDirectly() },
                    modifier = Modifier.weight(1.2f),
                )
                TextButton(
                    text = "所在目录",
                    onClick = {
                        DownloadFileOpener.openContainingFolder(context, task)?.let { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    InAppImageDialog(
        bitmap = previewBitmap,
        title = task.fileName,
        onClose = { previewBitmap = null },
    )
}

@Composable
private fun HighlightedFolderHint() {
    Text(
        text = "点卡片可直接打开 · 保存在 Download/糯糯/",
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

private fun statusLine(task: DownloadTaskEntity, stats: DownloadStats?): String = when (task.status) {
    DownloadTaskEntity.STATUS_PENDING -> buildString {
        append("等待中")
        if (task.totalSize > 0) append(" · ").append(formatSize(task.totalSize))
    }

    DownloadTaskEntity.STATUS_DOWNLOADING -> buildString {
        append(formatSize(task.downloadedSize))
        if (task.totalSize > 0) append(" / ").append(formatSize(task.totalSize))
        stats?.let { s ->
            if (s.mergePercent >= 0) {
                append(" · 正在合并分片 ").append(s.mergePercent).append("%")
            } else {
                append(" · ").append(formatSpeed(s.speed))
                if (s.remainMillis > 0) append(" · 剩余 ").append(formatDuration(s.remainMillis))
                if (s.chunkCount > 0) append(" · ").append(s.chunkCount).append(" 线程")
            }
        }
    }

    DownloadTaskEntity.STATUS_PAUSED -> buildString {
        append("已暂停 · ").append(formatSize(task.downloadedSize))
        if (task.totalSize > 0) append(" / ").append(formatSize(task.totalSize))
    }

    DownloadTaskEntity.STATUS_COMPLETED -> buildString {
        append("已完成 · ").append(formatSize(task.totalSize))
        if (task.avgSpeed > 0) append(" · 平均 ").append(formatSpeed(task.avgSpeed))
    }

    DownloadTaskEntity.STATUS_FAILED -> "下载失败：" + task.errorMsg.ifBlank { "未知错误，可点继续重试" }

    else -> DownloadTaskEntity.statusText(task.status)
}
