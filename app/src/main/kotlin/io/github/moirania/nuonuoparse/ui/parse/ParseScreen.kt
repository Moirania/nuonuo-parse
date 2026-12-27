/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.parse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yunx.app.data.db.HistoryEntity
import com.yunx.app.data.network.SharePlatform
import com.yunx.app.data.network.model.ShareFile
import com.yunx.app.data.network.video.VideoMedia
import com.yunx.app.data.network.video.VideoMediaKind
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.ui.viewmodel.ResolveUiState
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.R
import io.github.moirania.nuonuoparse.ui.components.formatRelativeTime
import io.github.moirania.nuonuoparse.ui.components.formatSize
import io.github.moirania.nuonuoparse.ui.components.historyLogo
import io.github.moirania.nuonuoparse.ui.components.historyPlatformLabel
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import io.github.moirania.nuonuoparse.ui.components.sharePlatformLogo
import io.github.moirania.nuonuoparse.ui.components.videoPlatformLogo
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
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ParseScreen(
    viewModel: ResolveViewModel,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit,
    history: List<HistoryEntity>,
    onDeleteHistory: (HistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val state = viewModel.uiState
    val keyboard = LocalSoftwareKeyboardController.current
    var lastTitle by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    // 从系统分享面板进来：填入输入框并立刻解析
    LaunchedEffect(sharedText) {
        val text = sharedText?.trim().orEmpty()
        if (text.isNotEmpty()) {
            onInputTextChange(text)
            viewModel.startVideoResolve(text, null)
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
            viewModel.startVideoResolve(text, null)
        }
    }

    BackHandler(enabled = state !is ResolveUiState.Idle) {
        if (state is ResolveUiState.Detail && viewModel.multiSelectMode) {
            viewModel.exitMultiSelect()
        } else if (state is ResolveUiState.Detail) {
            viewModel.navigateBack()
        } else {
            viewModel.backToInput()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        when (state) {
            ResolveUiState.Idle -> InputContent(
                inputText = inputText,
                onInputTextChange = {
                    if (inputError != null) inputError = null
                    onInputTextChange(it)
                },
                inputError = inputError,
                onSubmit = { submit(inputText) },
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
                message = state.message,
                onRetry = {
                    val text = inputText.trim()
                    if (text.isNotEmpty()) viewModel.startVideoResolve(text, null)
                },
                onBack = { viewModel.backToInput() },
            )

            is ResolveUiState.Detail -> DetailContent(
                viewModel = viewModel,
                state = state,
            )

            is ResolveUiState.Video -> VideoContent(
                viewModel = viewModel,
                state = state,
            )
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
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
                if (inputError != null) {
                    Text(
                        text = inputError,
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
                            Text(
                                text = if (viewModel.isGuest) {
                                    "未登录 · 可直接查看列表，部分文件支持游客直链下载"
                                } else {
                                    "已登录 · 支持取直链下载"
                                },
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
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
