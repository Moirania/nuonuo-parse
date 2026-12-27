/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.parse

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yunx.app.data.db.HistoryEntity
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.network.ShareLinkParser
import com.yunx.app.data.network.SharePlatform
import com.yunx.app.data.network.model.ShareFile
import com.yunx.app.data.network.video.VideoMedia
import com.yunx.app.data.network.video.VideoLinkParser
import com.yunx.app.data.network.video.VideoMediaKind
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.ui.viewmodel.ResolveUiState
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.R
import io.github.moirania.nuonuoparse.ui.components.formatDuration
import io.github.moirania.nuonuoparse.ui.components.formatRelativeTime
import io.github.moirania.nuonuoparse.ui.components.formatSize
import io.github.moirania.nuonuoparse.ui.components.historyLogo
import io.github.moirania.nuonuoparse.ui.components.historyPlatformLabel
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import io.github.moirania.nuonuoparse.ui.login.LoginTarget
import io.github.moirania.nuonuoparse.ui.login.netdiskLoginLabel
import io.github.moirania.nuonuoparse.ui.login.toNetdiskLoginKey
import io.github.moirania.nuonuoparse.ui.components.sharePlatformLogo
import io.github.moirania.nuonuoparse.ui.components.videoPlatformLogo
import io.github.moirania.nuonuoparse.util.ClipboardLink
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ParseScreen(
    viewModel: ResolveViewModel,
    ytDlpController: YtDlpController,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit,
    clipboardLink: ClipboardLink?,
    onClipboardPaste: (ClipboardLink) -> Unit,
    onClipboardDismiss: () -> Unit,
    history: List<HistoryEntity>,
    onDeleteHistory: (HistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLogin: (LoginTarget?) -> Unit = {},
) {
    val state = viewModel.uiState
    val genericState = ytDlpController.state
    val keyboard = LocalSoftwareKeyboardController.current
    var lastTitle by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    fun isYunxSupported(text: String): Boolean {
        if (ShareLinkParser.parse(text) != null) return true
        if (runCatching { VideoLinkParser.parse(text) }.getOrNull() != null) return true
        return Regex("""https?://(?:www\.)?github\.com/[^\s]+""", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)
    }

    fun startResolve(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) {
            inputError = "先把链接粘贴进来哦"
            return
        }
        inputError = null
        keyboard?.hide()
        // 先清掉上一次的通用解析结果，避免遮住新的解析状态
        ytDlpController.reset()
        if (isYunxSupported(text)) {
            viewModel.startVideoResolve(text, null)
        } else {
            ytDlpController.resolve(text)
        }
    }

    // 从系统分享面板进来：填入输入框并立刻解析
    LaunchedEffect(sharedText) {
        val text = sharedText?.trim().orEmpty()
        if (text.isNotEmpty()) {
            onInputTextChange(text)
            startResolve(text)
            onSharedTextConsumed()
        }
    }
    // 开始下载后自动跳到「下载」页
    LaunchedEffect(viewModel.downloadStarted) {
        if (viewModel.downloadStarted) {
            viewModel.consumeDownloadStarted()
            viewModel.consumeDownloadError()
            onOpenDownloads()
        }
    }
    LaunchedEffect(state) {
        when (state) {
            is ResolveUiState.Detail -> lastTitle = state.session.title.ifBlank { state.session.shareId }
            is ResolveUiState.Video -> lastTitle = state.result.title
            else -> Unit
        }
    }

    val submit: (String) -> Unit = { raw ->
        val text = raw.trim()
        if (text.isEmpty()) {
            inputError = "先把链接粘贴进来哦"
        } else {
            inputError = null
            keyboard?.hide()
            ytDlpController.reset()
            if (isYunxSupported(text)) {
                viewModel.startVideoResolve(text, null)
            } else {
                ytDlpController.resolve(text)
            }
        }
    }

    BackHandler(enabled = genericState !is GenericState.Idle || state !is ResolveUiState.Idle) {
        when {
            genericState !is GenericState.Idle -> ytDlpController.reset()
            state is ResolveUiState.Detail && viewModel.multiSelectMode -> viewModel.exitMultiSelect()
            state is ResolveUiState.Detail -> viewModel.navigateBack()
            else -> viewModel.backToInput()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        if (genericState !is GenericState.Idle) {
            AnimatedContent(
                targetState = genericState,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 10 }) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically(tween(200)) { -it / 12 })
                },
                label = "genericState",
            ) { generic ->
                when (generic) {
                    is GenericState.Loading -> GenericLoadingContent(
                        url = generic.url,
                        onBack = { ytDlpController.reset() },
                    )

                    is GenericState.Error -> GenericErrorContent(
                        message = generic.message,
                        onRetry = { ytDlpController.retry() },
                        onBack = { ytDlpController.reset() },
                    )

                    is GenericState.Video -> GenericVideoContent(
                        info = generic.info,
                        onDownload = { onOpenDownloads() },
                        onBack = { ytDlpController.reset() },
                    )

                    is GenericState.Playlist -> GenericPlaylistContent(
                        info = generic.info,
                        onOpenEntry = { url -> ytDlpController.resolve(url) },
                        onBack = { ytDlpController.reset() },
                    )

                    GenericState.Idle -> Unit
                }
            }
        } else {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 12 }) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically(tween(200)) { -it / 16 })
                },
                label = "parseState",
            ) { current ->
                when (current) {
                    ResolveUiState.Idle -> InputContent(
                        inputText = inputText,
                        onInputTextChange = {
                            if (inputError != null) inputError = null
                            onInputTextChange(it)
                        },
                        inputError = inputError,
                        onSubmit = { submit(inputText) },
                        clipboardLink = clipboardLink,
                        onClipboardPaste = { link ->
                            inputError = null
                            onClipboardPaste(link)
                        },
                        onClipboardDismiss = onClipboardDismiss,
                        history = history,
                        onHistoryClick = { entry ->
                            onInputTextChange(entry.link)
                            submit(entry.link)
                        },
                        onDeleteHistory = onDeleteHistory,
                        onClearHistory = onClearHistory,
                    )

                    ResolveUiState.Loading -> LoadingContent(
                        title = lastTitle,
                        onBack = { viewModel.backToInput() },
                    )

                    is ResolveUiState.Error -> ErrorContent(
                        message = current.message,
                        onRetry = {
                            val text = inputText.trim()
                            if (text.isNotEmpty()) {
                                if (isYunxSupported(text)) viewModel.startVideoResolve(text, null)
                                else ytDlpController.resolve(text)
                            }
                        },
                        onTryGeneric = if (inputText.isNotBlank()) {
                            { ytDlpController.resolve(inputText.trim()) }
                        } else {
                            null
                        },
                        onBack = { viewModel.backToInput() },
                        onOpenLogin = {
                            onOpenLogin(guessLoginTarget(inputText, current.message))
                        },
                    )

                    is ResolveUiState.Detail -> DetailContent(
                        viewModel = viewModel,
                        state = current,
                        onOpenLogin = { target -> onOpenLogin(target) },
                    )

                    is ResolveUiState.Video -> VideoContent(
                        viewModel = viewModel,
                        state = current,
                    )
                }
            }
        }
    }

    DownloadLinkDialog(viewModel)
    BatchProgressDialog(viewModel)
}

/* ------------------------------------------------------------------ */
/* 输入页                                                              */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InputContent(
    inputText: String,
    onInputTextChange: (String) -> Unit,
    inputError: String?,
    onSubmit: () -> Unit,
    clipboardLink: ClipboardLink?,
    onClipboardPaste: (ClipboardLink) -> Unit,
    onClipboardDismiss: () -> Unit,
    history: List<HistoryEntity>,
    onHistoryClick: (HistoryEntity) -> Unit,
    onDeleteHistory: (HistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val clipboard = LocalClipboardManager.current
    var copiedHint by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            TopAppBar(
                title = "糯糯",
                largeTitle = "NuoNuo（糯糯）",
                subtitle = "把链接丢进来，剩下的交给糯糯",
                scrollBehavior = scrollBehavior,
            )
        }

        item {
            AnimatedVisibility(
                visible = clipboardLink != null,
                enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { -it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 2 },
            ) {
                val link = clipboardLink
                if (link != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                            .animateContentSize(),
                        insideMargin = PaddingValues(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Link),
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "剪贴板里发现链接",
                                    style = MiuixTheme.textStyles.subtitle,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${link.platformLabel} · ${link.url}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                text = "忽略",
                                onClick = onClipboardDismiss,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                            Button(
                                onClick = { onClipboardPaste(link) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                            ) {
                                Text("粘贴", style = MiuixTheme.textStyles.button)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
                    .animateContentSize(),
                insideMargin = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.app_icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "你好呀，我是糯糯",
                            style = MiuixTheme.textStyles.title4,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "网盘分享、视频图文、GitHub 仓库都能解析，粘贴链接就能下载。",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                insideMargin = PaddingValues(12.dp),
            ) {
                TextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = "粘贴分享链接、口令或整段分享文案",
                    useLabelAsPlaceholder = true,
                    minLines = 3,
                    maxLines = 6,
                    trailingIcon = {
                        if (inputText.isNotEmpty()) {
                            IconButton(onClick = { onInputTextChange("") }) {
                                Icon(
                                    imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Close1),
                                    contentDescription = "清空",
                                )
                            }
                        }
                    },
                )
                AnimatedVisibility(
                    visible = inputError != null,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 2 },
                    exit = fadeOut(tween(120)),
                ) {
                    Text(
                        text = inputError.orEmpty(),
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        text = if (copiedHint) "已粘贴" else "粘贴",
                        onClick = {
                            val text = clipboard.getText()?.text
                            if (!text.isNullOrBlank()) {
                                onInputTextChange(text)
                                copiedHint = true
                            }
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onSubmit,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("解析一下", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        item {
            SmallTitle(text = "支持的平台")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                insideMargin = PaddingValues(14.dp),
            ) {
                Text(
                    text = "网盘 · 代码仓库",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SharePlatform.entries.forEach { platform ->
                        PlatformBadge(
                            logoRes = sharePlatformLogo(platform),
                            label = platform.displayName,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "视频 · 图文",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VideoPlatform.entries.forEach { platform ->
                        PlatformBadge(
                            logoRes = videoPlatformLogo(platform),
                            label = platform.displayName,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "更多网站（yt-dlp 通用引擎）",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("YouTube", "X", "TikTok", "Instagram", "等上千个网站").forEach { label ->
                        TextBadge(label)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "下载的文件统一保存在 /storage/emulated/0/Download/糯糯/ 文件夹里。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        item {
            SmallTitle(text = "最近解析")
            if (history.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    insideMargin = PaddingValues(18.dp),
                ) {
                    Text(
                        text = "还没有解析记录。\n解析过的链接会出现在这里，点一下就能重新解析。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    history.take(8).forEach { entry ->
                        val logo = historyLogo(entry.sourceType, entry.platform)
                        ArrowPreference(
                            title = entry.title.ifBlank { entry.link },
                            summary = buildString {
                                append(historyPlatformLabel(entry.sourceType, entry.platform))
                                if (entry.detail.isNotBlank()) append(" · ").append(entry.detail)
                                append(" · ").append(formatRelativeTime(entry.lastResolvedAt))
                            },
                            startAction = if (logo != null) {
                                {
                                    Image(
                                        painter = painterResource(logo),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                }
                            } else {
                                null
                            },
                            endActions = {
                                IconButton(
                                    onClick = { onDeleteHistory(entry) },
                                    minWidth = 36.dp,
                                    minHeight = 36.dp,
                                ) {
                                    Icon(
                                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Delete),
                                        contentDescription = "删除这条记录",
                                        modifier = Modifier.size(20.dp),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                }
                            },
                            onClick = { onHistoryClick(entry) },
                        )
                    }
                    TextButton(
                        text = "清空解析记录",
                        onClick = onClearHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformBadge(
    logoRes: Int,
    label: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(58.dp),
    ) {
        Image(
            painter = painterResource(logoRes),
            contentDescription = label,
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TextBadge(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
}

/* ------------------------------------------------------------------ */
/* 加载 / 错误                                                         */
/* ------------------------------------------------------------------ */

@Composable
private fun LoadingContent(
    title: String,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = title.ifBlank { "解析中" },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = "糯糯正在努力解析…",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onTryGeneric: (() -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = "解析失败",
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(18.dp),
            ) {
                Text(
                    text = "呜…这次没解析出来",
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message.ifBlank { "请检查链接是否完整，或稍后再试。" },
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = "返回",
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("重试", style = MiuixTheme.textStyles.button)
                    }
                }
                if (onOpenLogin != null && isLoginRelatedError(message)) {
                    Spacer(Modifier.height(12.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenLogin() },
                        insideMargin = PaddingValues(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "这条提示和登录状态有关，点这里去登录账号",
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "登录成功并保存后返回这里，再点上面的「重试」就可以了。账号 Cookie 只保存在你的手机里。",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Icon(
                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronForward),
                                contentDescription = "去登录",
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (onTryGeneric != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        text = "用通用引擎（yt-dlp）再试一次",
                        onClick = onTryGeneric,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* 网盘 / GitHub 详情页                                                */
/* ------------------------------------------------------------------ */

@Composable
private fun DetailContent(
    viewModel: ResolveViewModel,
    state: ResolveUiState.Detail,
    onOpenLogin: (LoginTarget) -> Unit = {},
) {
    val scrollBehavior = MiuixScrollBehavior()
    val platform = viewModel.sharePlatform
    val files = state.files
    val multi = viewModel.multiSelectMode
    val selectedCount = viewModel.selected.size

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = state.session.title.ifBlank { platform.displayName },
            navigationIcon = {
                IconButton(onClick = {
                    if (multi) viewModel.exitMultiSelect() else viewModel.navigateBack()
                }) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
            actions = {
                if (files.isNotEmpty()) {
                    TextButton(
                        text = if (multi) "取消" else "多选",
                        onClick = {
                            if (multi) {
                                viewModel.exitMultiSelect()
                            } else {
                                viewModel.enterMultiSelect(files.first())
                            }
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
            scrollBehavior = scrollBehavior,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(sharePlatformLogo(platform)),
                            contentDescription = platform.displayName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = platform.displayName,
                                style = MiuixTheme.textStyles.title4,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            if (viewModel.isGuest) {
                                Text(
                                    text = "未登录 · 点这里去登录（登录后取链更稳、画质更高）",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val key = platform.toNetdiskLoginKey()
                                            if (key != null) onOpenLogin(LoginTarget.Netdisk(key, false))
                                        }
                                        .padding(vertical = 4.dp),
                                )
                            } else {
                                Text(
                                    text = "已登录 · 支持取直链下载",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }

            if (viewModel.pathNames.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = "返回上一级",
                            summary = "当前路径：根目录 / " + viewModel.pathNames.joinToString(" / "),
                            startAction = {
                                Icon(
                                    imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Folder),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { viewModel.goBack() },
                        )
                    }
                }
            }

            item {
                SmallTitle(text = if (files.isEmpty()) "文件" else "文件（${files.size}）")
            }

            if (files.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(20.dp),
                    ) {
                        Text(
                            text = "这里空空的，没有文件。",
                            modifier = Modifier.fillMaxWidth(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        files.forEach { file ->
                            val isMore = file.fid.startsWith("github:more_")
                            val checked = viewModel.selected.any { it.fid == file.fid }
                            ArrowPreference(
                                title = when {
                                    isMore -> file.fname.ifBlank { "加载更多" }
                                    file.fname.isBlank() -> "未命名"
                                    else -> file.fname
                                },
                                summary = when {
                                    isMore -> "点击继续加载"
                                    file.isdir -> "文件夹 · 点开看看"
                                    else -> formatSize(file.fsize)
                                },
                                startAction = {
                                    if (multi && !isMore) {
                                        Checkbox(
                                            state = ToggleableState(checked),
                                            onClick = { viewModel.toggleSelect(file) },
                                        )
                                    } else {
                                        Icon(
                                            imageVector = rememberSymbolIcon(
                                                if (file.isdir) MiuixIcons.Symbol.Folder else MiuixIcons.Symbol.File,
                                            ),
                                            contentDescription = null,
                                            tint = if (file.isdir) {
                                                MiuixTheme.colorScheme.primary
                                            } else {
                                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            },
                                        )
                                    }
                                },
                                endActions = if (!multi && !isMore) {
                                    {
                                        IconButton(
                                            onClick = {
                                                if (file.isdir) {
                                                    viewModel.downloadFolder(file)
                                                } else {
                                                    viewModel.fetchDownloadLink(file)
                                                }
                                            },
                                            minWidth = 36.dp,
                                            minHeight = 36.dp,
                                        ) {
                                            Icon(
                                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Download),
                                                contentDescription = if (file.isdir) "下载整个文件夹" else "下载",
                                                modifier = Modifier.size(20.dp),
                                                tint = MiuixTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                } else {
                                    {}
                                },
                                onClick = {
                                    when {
                                        isMore -> viewModel.openFolder(file)
                                        multi -> viewModel.toggleSelect(file)
                                        file.isdir -> viewModel.openFolder(file)
                                        else -> viewModel.fetchDownloadLink(file)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        if (multi) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    text = "全选",
                    onClick = { viewModel.toggleSelectAll(files.filterNot { it.fid.startsWith("github:more_") }) },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { viewModel.batchDownload() },
                    enabled = selectedCount > 0 && !viewModel.isBatchWorking,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("下载所选（$selectedCount）", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* 视频 / 图文结果页                                                    */
/* ------------------------------------------------------------------ */

@Composable
private fun VideoContent(
    viewModel: ResolveViewModel,
    state: ResolveUiState.Video,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val result = state.result
    val videos = result.medias.filter { it.kind == VideoMediaKind.VIDEO }
    val images = result.medias.filter { it.kind == VideoMediaKind.IMAGE }
    val audios = result.medias.filter { it.kind == VideoMediaKind.AUDIO }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = result.platform.displayName,
            navigationIcon = {
                IconButton(onClick = { viewModel.backToInput() }) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
            actions = {
                if (result.medias.isNotEmpty()) {
                    TextButton(
                        text = "全部下载",
                        onClick = { viewModel.downloadAllVideoMedia() },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
            scrollBehavior = scrollBehavior,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(videoPlatformLogo(result.platform)),
                            contentDescription = result.platform.displayName,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(9.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = result.platform.displayName,
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = result.title.ifBlank { "未命名作品" },
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    val meta = buildList {
                        if (result.author.isNotBlank()) add(result.author)
                        if (result.timestampSeconds > 0) {
                            add(formatRelativeTime(result.timestampSeconds * 1000L))
                        }
                        if (result.videoCount > 0) add("${result.videoCount} 个视频")
                        if (result.imageCount > 0) add("${result.imageCount} 张图片")
                        if (result.audioCount > 0) add("${result.audioCount} 个音频")
                    }
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta.joinToString(" · "),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (result.text.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = result.text,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (result.notice.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = result.notice,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (videos.isNotEmpty()) {
                item { SmallTitle(text = "视频（${videos.size}）") }
                item {
                    MediaCard(
                        medias = videos,
                        labelOf = { media ->
                            media.quality.ifBlank { "视频" } +
                                if (media.audioUrl.isNotBlank()) " · 含音轨，自动合轨" else ""
                        },
                        onDownload = { viewModel.downloadVideoMedia(it) },
                    )
                }
            }
            if (audios.isNotEmpty()) {
                item { SmallTitle(text = "音频（${audios.size}）") }
                item {
                    MediaCard(
                        medias = audios,
                        labelOf = { it.quality.ifBlank { "音频" } },
                        onDownload = { viewModel.downloadVideoMedia(it) },
                    )
                }
            }
            if (images.isNotEmpty()) {
                item { SmallTitle(text = "图片（${images.size}）") }
                item {
                    MediaCard(
                        medias = images,
                        labelOf = { media ->
                            media.quality.ifBlank { "图片" } +
                                if (media.motionUrl.isNotBlank()) " · 实况" else ""
                        },
                        onDownload = { viewModel.downloadVideoMedia(it) },
                        numbered = true,
                    )
                }
            }
            if (result.medias.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(20.dp),
                    ) {
                        Text(
                            text = "这次没有解析到可下载的内容。",
                            modifier = Modifier.fillMaxWidth(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaCard(
    medias: List<VideoMedia>,
    labelOf: (VideoMedia) -> String,
    onDownload: (VideoMedia) -> Unit,
    numbered: Boolean = false,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        medias.forEachIndexed { index, media ->
            val title = media.fileName.ifBlank {
                if (numbered) "第 ${index + 1} 张" else "第 ${index + 1} 个"
            }
            val summary = buildString {
                append(labelOf(media))
                if (media.size > 0) append(" · ").append(formatSize(media.size))
                if (media.isHls) append(" · HLS 流")
            }
            ArrowPreference(
                title = title,
                summary = summary,
                startAction = {
                    Icon(
                        imageVector = rememberSymbolIcon(
                            when (media.kind) {
                                VideoMediaKind.VIDEO -> MiuixIcons.Symbol.Download
                                VideoMediaKind.IMAGE -> MiuixIcons.Symbol.File
                                VideoMediaKind.AUDIO -> MiuixIcons.Symbol.File
                            },
                        ),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                    )
                },
                endActions = {
                    IconButton(
                        onClick = { onDownload(media) },
                        minWidth = 36.dp,
                        minHeight = 36.dp,
                    ) {
                        Icon(
                            imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Download),
                            contentDescription = "下载",
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.primary,
                        )
                    }
                },
                onClick = { onDownload(media) },
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* 弹窗：下载直链 / 批量进度                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun DownloadLinkDialog(viewModel: ResolveViewModel) {
    val link = viewModel.downloadLink
    val error = viewModel.downloadError
    val fetching = viewModel.isFetchingDownloadLink
    val show = fetching || link != null || error != null
    val clipboard = LocalClipboardManager.current
    var copied by remember(link?.downloadUrl) { mutableStateOf(false) }

    OverlayDialog(
        show = show,
        title = when {
            fetching -> "正在获取下载直链"
            link != null -> "下载直链"
            else -> "取链失败"
        },
        summary = when {
            fetching -> link?.filename
            link != null -> "${link.filename} · ${formatSize(link.size)}"
            else -> null
        },
        onDismissRequest = {
            if (fetching) Unit else if (link != null) viewModel.dismissDownloadDialog() else viewModel.consumeDownloadError()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                fetching -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                link != null -> {
                    SelectionContainer {
                        Text(
                            text = link.downloadUrl,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (link.isHls) {
                        Text(
                            text = "这是 HLS（m3u8）流地址，下载时会自动合并分片。",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            text = if (copied) "已复制" else "复制链接",
                            onClick = {
                                clipboard.setText(AnnotatedString(link.downloadUrl))
                                copied = true
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                        Button(
                            onClick = { viewModel.startDownload(link) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Text("开始下载", style = MiuixTheme.textStyles.button)
                        }
                    }
                    TextButton(
                        text = "关闭",
                        onClick = { viewModel.dismissDownloadDialog() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }

                else -> {
                    Text(
                        text = error.orEmpty(),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                    Button(
                        onClick = { viewModel.consumeDownloadError() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("知道了", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchProgressDialog(viewModel: ResolveViewModel) {
    val working = viewModel.isBatchWorking
    OverlayDialog(
        show = working,
        title = "正在准备下载",
        summary = viewModel.batchProgress ?: "正在收集文件…",
        onDismissRequest = null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            TextButton(
                text = "取消",
                onClick = { viewModel.cancelBatch() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* 通用引擎（yt-dlp）结果页                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun GenericLoadingContent(
    url: String,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = "通用解析中",
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = "糯糯正在用通用引擎解析…",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = url,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GenericErrorContent(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = "通用解析失败",
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(18.dp),
            ) {
                Text(
                    text = "这个链接通用引擎也没解析出来",
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message.ifBlank { "请检查链接是否完整，或者稍后再试。" },
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = "返回",
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("重试", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
private fun GenericVideoContent(
    info: YtDlpInfo,
    onDownload: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    var busyUrl by remember { mutableStateOf<String?>(null) }

    val combined = info.formats
        .filter { it.hasVideo && it.hasAudio }
        .sortedWith(compareByDescending<YtDlpFormat> { it.height }.thenByDescending { it.filesize })
    val audioOnly = info.formats
        .filter { !it.hasVideo && it.hasAudio }
        .sortedByDescending { it.filesize }
    // 引擎的合轨器只处理 mp4 视频轨 + m4a 音轨，所以只保留可合并的 mp4 视频轨
    val bestAudio = audioOnly.firstOrNull { it.ext == "m4a" || it.ext == "mp4" }
    val videoOnly = if (bestAudio == null) {
        emptyList()
    } else {
        info.formats
            .filter { it.hasVideo && !it.hasAudio && it.ext == "mp4" }
            .sortedWith(
                compareByDescending<YtDlpFormat> { it.height }
                    .thenByDescending { !it.protocol.startsWith("m3u8") }
                    .thenByDescending { it.filesize },
            )
            .distinctBy { it.height }
    }

    fun startDownload(fmt: YtDlpFormat, audio: YtDlpFormat?) {
        if (busyUrl != null) return
        busyUrl = fmt.url
        scope.launch {
            val ext = fmt.ext.ifBlank { if (fmt.hasVideo) "mp4" else "m4a" }
            val fileName = sanitizeFileName(info.title.ifBlank { "nuonuo_${System.currentTimeMillis()}" }) + "." + ext
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    DownloadManagerHolder.get(context).enqueue(
                        url = fmt.url,
                        fileName = fileName,
                        headers = fmt.httpHeaders,
                        size = if (fmt.filesize > 0) fmt.filesize else -1L,
                        platform = "ytdlp",
                        mergeAudioUrl = audio?.url ?: "",
                        mergeAudioHeaders = audio?.httpHeaders ?: emptyMap(),
                    )
                }
            }
            busyUrl = null
            if (result.isSuccess) {
                onDownload()
            } else {
                Toast.makeText(
                    context,
                    "加入下载失败：${result.exceptionOrNull()?.message ?: "未知错误"}",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = info.site.ifBlank { "通用解析" },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
            scrollBehavior = scrollBehavior,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .animateContentSize(),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = info.site.ifBlank { "通用引擎" } + if (info.uploader.isNotBlank()) " · ${info.uploader}" else "",
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = info.title.ifBlank { "未命名作品" },
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    val meta = buildList {
                        if (info.duration > 0) add(formatDuration(info.duration * 1000L))
                        if (info.formats.isNotEmpty()) add("${info.formats.size} 个可选格式")
                    }
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta.joinToString(" · "),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            if (combined.isNotEmpty()) {
                item { SmallTitle(text = "视频（自带音轨）") }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        combined.take(14).forEach { fmt ->
                            FormatRow(
                                fmt = fmt,
                                summarySuffix = "视频 + 音轨",
                                busy = busyUrl == fmt.url,
                                onClick = { startDownload(fmt, null) },
                            )
                        }
                    }
                }
            }

            if (videoOnly.isNotEmpty()) {
                item { SmallTitle(text = "视频（需要合并音轨）") }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        videoOnly.take(14).forEach { fmt ->
                            val mergeable = fmt.ext == "mp4" && bestAudio != null
                            val suffix = if (mergeable) {
                                "视频轨，将自动合并最佳音轨（${bestAudio!!.ext}）"
                            } else {
                                "视频轨，无音轨或暂不支持自动合并"
                            }
                            FormatRow(
                                fmt = fmt,
                                summarySuffix = suffix,
                                busy = busyUrl == fmt.url,
                                enabled = mergeable,
                                onClick = { if (mergeable) startDownload(fmt, bestAudio) },
                            )
                        }
                    }
                }
            }

            if (audioOnly.isNotEmpty()) {
                item { SmallTitle(text = "音频") }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        audioOnly.take(10).forEach { fmt ->
                            FormatRow(
                                fmt = fmt,
                                summarySuffix = "音频",
                                busy = busyUrl == fmt.url,
                                onClick = { startDownload(fmt, null) },
                            )
                        }
                    }
                }
            }

            if (info.formats.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(20.dp),
                    ) {
                        Text(
                            text = "这个链接没有解析到可直接下载的格式。",
                            modifier = Modifier.fillMaxWidth(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "通用引擎由 yt-dlp 提供，支持 YouTube、X、TikTok、Instagram 等上千个网站；下载的文件会保存在 Download/糯糯/ 里。",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FormatRow(
    fmt: YtDlpFormat,
    summarySuffix: String,
    busy: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val title = buildString {
        when {
            fmt.height > 0 -> append("${fmt.height}p")
            fmt.formatNote.isNotBlank() -> append(fmt.formatNote)
            fmt.hasVideo -> append("视频")
            else -> append("音频")
        }
        if (fmt.fps > 30.5) append(" ${fmt.fps.toInt()}fps")
        if (fmt.ext.isNotBlank()) append(" · ${fmt.ext.uppercase()}")
    }
    val summary = buildString {
        append(summarySuffix)
        if (fmt.filesize > 0) append(" · ").append(formatSize(fmt.filesize))
        if (fmt.formatId.isNotBlank()) append(" · ").append(fmt.formatId)
    }
    ArrowPreference(
        title = if (busy) "正在加入下载…" else title,
        summary = summary,
        enabled = enabled && !busy,
        startAction = {
            Icon(
                imageVector = rememberSymbolIcon(
                    if (fmt.hasVideo) MiuixIcons.Symbol.Download else MiuixIcons.Symbol.File,
                ),
                contentDescription = null,
                tint = if (enabled) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        },
        endActions = {
            IconButton(
                onClick = onClick,
                enabled = enabled && !busy,
                minWidth = 36.dp,
                minHeight = 36.dp,
            ) {
                Icon(
                    imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Download),
                    contentDescription = "下载",
                    modifier = Modifier.size(20.dp),
                    tint = if (enabled) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun GenericPlaylistContent(
    info: YtDlpInfo,
    onOpenEntry: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = info.title.ifBlank { "列表" },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
            scrollBehavior = scrollBehavior,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = info.site.ifBlank { "列表" },
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = info.title.ifBlank { "未命名列表" },
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "共 ${info.entries.size} 个条目，点一个继续解析。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            item { SmallTitle(text = "列表内容") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    info.entries.forEach { entry ->
                        ArrowPreference(
                            title = entry.title.ifBlank { "未命名条目" },
                            summary = buildString {
                                if (entry.uploader.isNotBlank()) append(entry.uploader).append(" · ")
                                if (entry.duration > 0) append(formatDuration(entry.duration * 1000L)).append(" · ")
                                append(entry.url)
                            },
                            startAction = {
                                Icon(
                                    imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Link),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenEntry(entry.url) },
                        )
                    }
                }
            }
        }
    }
}

private fun sanitizeFileName(name: String): String {
    val cleaned = name.replace(Regex("""[\\/:*?"<>|\r\n\t]"""), "_")
        .trim()
        .trim('.')
        .take(80)
    return cleaned.ifBlank { "nuonuo_${System.currentTimeMillis()}" }
}


private fun isLoginRelatedError(message: String): Boolean {
    val lower = message.lowercase()
    return listOf(
        "未登录", "请先登录", "需要登录", "登录后", "登录已", "登录失效", "重新登录",
        "cookie 失效", "cookie 过期", "cookie失效", "登录过期", "凭据", "凭证失效", "unauthorized",
    ).any { it in lower || it in message }
}

private fun guessLoginTarget(text: String, message: String): LoginTarget? {
    val share = runCatching { ShareLinkParser.parse(text) }.getOrNull()
    if (share != null) {
        val key = share.platform.toNetdiskLoginKey()
        if (key != null) return LoginTarget.Netdisk(key, false)
    }
    val video = runCatching { VideoLinkParser.parse(text) }.getOrNull()
    if (video != null) return LoginTarget.Video(video.platform, false)

    val source = (text + " " + message).lowercase()
    val hostMap = listOf(
        "quark.cn" to "quark",
        "uc.cn" to "uc",
        "xunlei.com" to "xunlei",
        "baidu.com" to "baidu",
        "123pan.com" to "pan123",
        "123865.com" to "pan123",
        "115.com" to "pan115",
        "139.com" to "c139",
        "caiyun.feixin" to "c139",
        "guangya" to "guangya",
        "ilanzou.com" to "ilanzou",
        "lanzou" to "lanzou",
        "bilibili.com" to "bilibili",
        "b23.tv" to "bilibili",
        "douyin.com" to "douyin",
        "tiktok.com" to "douyin",
        "xiaohongshu.com" to "xhs",
        "xhslink.com" to "xhs",
        "kuaishou.com" to "kuaishou",
        "weibo.com" to "weibo",
        "pixiv.net" to "pixiv",
    )
    for ((domain, key) in hostMap) {
        if (domain in source) {
            if (key in listOf("quark", "uc", "xunlei", "baidu", "pan123", "pan115", "c139", "guangya", "ilanzou", "lanzou")) {
                return LoginTarget.Netdisk(key, false)
            }
            val vp = VideoPlatform.entries.firstOrNull { it.name.lowercase() == key }
            if (vp != null) return LoginTarget.Video(vp, false)
        }
    }
    return null
}
