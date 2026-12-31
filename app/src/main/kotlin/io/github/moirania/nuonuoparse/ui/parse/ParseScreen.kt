/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.parse

import android.os.Handler
import android.os.Looper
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
import com.yunx.app.R as EngineR
import com.yunx.app.data.db.HistoryEntity
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.download.SlideshowComposer
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.data.network.CnbLinkParser
import com.yunx.app.data.network.ShareLinkParser
import com.yunx.app.data.network.GiteeLinkParser
import com.yunx.app.data.network.CtfileLinkParser
import com.yunx.app.data.network.SharePlatform
import com.yunx.app.data.network.model.ShareFile
import com.yunx.app.data.network.video.VideoMedia
import com.yunx.app.data.network.video.VideoLinkParser
import com.yunx.app.data.network.video.VideoMediaKind
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.ui.viewmodel.ResolveUiState
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.R
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.ui.components.ActionIconButton
import io.github.moirania.nuonuoparse.ui.components.formatDuration
import io.github.moirania.nuonuoparse.ui.components.platformLogoColorFilter
import io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo
import io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage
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
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableIntStateOf
import io.github.moirania.nuonuoparse.AppPrefs
import io.github.moirania.nuonuoparse.ui.tools.BatchResolveDialog
import io.github.moirania.nuonuoparse.ui.tools.CookieManageDialog
import io.github.moirania.nuonuoparse.ui.tools.DirectLinkDialog
import io.github.moirania.nuonuoparse.ui.tools.KernelUpdateDialog
import io.github.moirania.nuonuoparse.ui.tools.MediaLinksShareDialog
import io.github.moirania.nuonuoparse.ui.tools.WebSniffDialog
import io.github.moirania.nuonuoparse.ui.tools.YtDlpFormatShareDialog
import io.github.moirania.nuonuoparse.util.AppUpdateController
import io.github.moirania.nuonuoparse.util.CaptionCleaner
import io.github.moirania.nuonuoparse.util.DirectLinkHelper
import io.github.moirania.nuonuoparse.util.SubtitleCoverSaver
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.icon.symbol.Key
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Update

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
    updateController: AppUpdateController? = null,
) {
    val state = viewModel.uiState
    val genericState = ytDlpController.state
    val keyboard = LocalSoftwareKeyboardController.current
    var lastTitle by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    fun isYunxSupported(text: String): Boolean {
        if (ShareLinkParser.parse(text) != null) return true
        if (CnbLinkParser.parse(text) != null) return true
        if (GiteeLinkParser.parse(text) != null) return true
        if (CtfileLinkParser.parse(text) != null) return true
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
        unsupportedLinkMessage(text)?.let {
            inputError = it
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
        val unsupported = unsupportedLinkMessage(text)
        if (unsupported != null) {
            inputError = unsupported
        } else if (text.isEmpty()) {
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
                        updateController = updateController,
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

    YunxDownloadLinkDialogHost(viewModel)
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
    updateController: AppUpdateController? = null,
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val clipboard = LocalClipboardManager.current
    var copiedHint by remember { mutableStateOf(false) }
    var showDirectLink by remember { mutableStateOf(false) }
    var showBatch by remember { mutableStateOf(false) }
    var showSniff by remember { mutableStateOf(false) }
    var showKernel by remember { mutableStateOf(false) }
    var showCookie by remember { mutableStateOf(false) }
    var historyQuery by remember { mutableStateOf("") }
    var historyFilter by remember { mutableIntStateOf(0) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val decoded = runCatching { DirectLinkHelper.decodeQrFromUri(context, uri) }.getOrNull()
            if (!decoded.isNullOrBlank()) {
                onInputTextChange(decoded)
                Toast.makeText(context, "已识别二维码并填入链接，点「解析一下」即可", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "没识别出二维码（圆形小程序码不支持），请换清晰、四周留白的方形二维码图", Toast.LENGTH_LONG).show()
            }
        }
    }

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
            val pendingUpdate = updateController?.availableUpdate
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                if (pendingUpdate != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clickable { updateController.openDialogForAvailable() },
                        insideMargin = PaddingValues(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "发现新版本 ${pendingUpdate.release.tagName}",
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "当前 ${BuildConfig.VERSION_NAME} · 点这里查看更新内容、下载并安装",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Icon(
                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronForward),
                                contentDescription = "查看更新",
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "特色工具",
                                style = MiuixTheme.textStyles.title4,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "参考 link-downloader · 右侧依次为 Cookie、内核、更新",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ActionIconButton(
                                symbol = MiuixIcons.Symbol.Key,
                                contentDescription = "Cookie 导入",
                                size = 36.dp,
                                iconSize = 19.dp,
                                tint = MiuixTheme.colorScheme.primary,
                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                onClick = { showCookie = true },
                            )
                            ActionIconButton(
                                symbol = MiuixIcons.Symbol.SystemUpdate,
                                contentDescription = "解析内核更新",
                                size = 36.dp,
                                iconSize = 19.dp,
                                tint = MiuixTheme.colorScheme.primary,
                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                onClick = { showKernel = true },
                            )
                            ActionIconButton(
                                symbol = MiuixIcons.Symbol.Update,
                                contentDescription = "检查应用更新",
                                size = 36.dp,
                                iconSize = 19.dp,
                                tint = MiuixTheme.colorScheme.primary,
                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                onClick = {
                                    if (updateController != null) updateController.openDialogForAvailable()
                                    else Toast.makeText(context, "更新组件未初始化", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val tiles = listOf(
                        TileItem("链接转直链分享", """解析 mp4/m3u8 直链
复制、分享、二维码""", MiuixIcons.Symbol.Link, { showDirectLink = true }),
                        TileItem("批量解析链接", """一次粘贴多条链接
汇总可分享直链""", MiuixIcons.Symbol.ListView, { showBatch = true }),
                        TileItem("网页资源嗅探", """从未专门适配的网页
里找出视频地址""", MiuixIcons.Symbol.Search, { showSniff = true }),
                        TileItem("识别二维码", """从相册选二维码图片
自动读出链接填入""", MiuixIcons.Symbol.Scan, { runCatching { qrPicker.launch("image/*") } }),
                    )
                    for (rowIndex in 0 until 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            tiles.subList(rowIndex * 2, rowIndex * 2 + 2).forEach { tile ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { tile.action() }
                                        .padding(12.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = rememberSymbolIcon(tile.icon),
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp),
                                            tint = MiuixTheme.colorScheme.primary,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tile.title,
                                            style = MiuixTheme.textStyles.subtitle,
                                            color = MiuixTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = tile.sub,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                        if (rowIndex == 0) Spacer(Modifier.height(8.dp))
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
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlatformBadge(logoRes = EngineR.drawable.logo_youtube, label = "YouTube")
                    PlatformBadge(logoRes = EngineR.drawable.logo_x, label = "X")
                    PlatformBadge(logoRes = EngineR.drawable.logo_tiktok, label = "TikTok")
                    PlatformBadge(logoRes = EngineR.drawable.logo_instagram, label = "Instagram")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "以及 yt-dlp 支持的上千个其他网站（境外站点需自备可用网络环境）",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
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
                val filteredHistory = remember(history, historyQuery, historyFilter) {
                    history.filter { entry ->
                        val typeOk = when (historyFilter) {
                            1 -> entry.sourceType == "DRIVE"
                            2 -> entry.sourceType == "VIDEO"
                            3 -> entry.sourceType != "DRIVE" && entry.sourceType != "VIDEO"
                            else -> true
                        }
                        val q = historyQuery.trim()
                        val qOk = q.isBlank() || entry.title.contains(q, ignoreCase = true) || entry.link.contains(q, ignoreCase = true)
                        typeOk && qOk
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    TextField(
                        value = historyQuery,
                        onValueChange = { historyQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "搜索历史（标题或链接）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("全部", "网盘", "视频", "其他").forEachIndexed { idx, label ->
                            val selected = historyFilter == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { historyFilter = idx }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(label, style = MiuixTheme.textStyles.footnote2,
                                    color = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (filteredHistory.isEmpty()) {
                        Text("没有匹配的记录", modifier = Modifier.padding(vertical = 10.dp),
                            style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                    filteredHistory.take(30).forEach { entry ->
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
                                        colorFilter = platformLogoColorFilter(logo),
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
                    )
                }
            }
        }
    }

    if (showDirectLink) {
        DirectLinkDialog(
            show = showDirectLink,
            initialUrl = "",
            onDismiss = { showDirectLink = false },
        )
    }
    if (showBatch) {
        BatchResolveDialog(
            show = showBatch,
            initialText = inputText,
            onDismiss = { showBatch = false },
        )
    }
    if (showSniff) {
        WebSniffDialog(
            show = showSniff,
            initialUrl = inputText,
            onDismiss = { showSniff = false },
        )
    }
    if (showKernel) {
        KernelUpdateDialog(
            show = showKernel,
            onDismiss = { showKernel = false },
        )
    }
    if (showCookie) {
        CookieManageDialog(
            show = showCookie,
            onDismiss = { showCookie = false },
        )
    }

}

private data class TileItem(
    val title: String,
    val sub: String,
    val icon: top.yukonga.miuix.kmp.symbol.VariableSymbol,
    val action: () -> Unit,
)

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
            colorFilter = platformLogoColorFilter(logoRes),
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
    YunxShareDetailHost(
        viewModel = viewModel,
        session = state.session,
        files = state.files,
        onOpenLogin = onOpenLogin,
    )
}

/* ------------------------------------------------------------------ */
/* 视频 / 图文结果页                                                    */
/* ------------------------------------------------------------------ */

@Composable
private fun VideoContent(
    viewModel: ResolveViewModel,
    state: ResolveUiState.Video,
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val result = state.result
    var showLinksShare by remember { mutableStateOf(false) }
    var expandText by remember { mutableStateOf(false) }
    val videos = result.medias.filter { it.kind == VideoMediaKind.VIDEO }
    val images = result.medias.filter { it.kind == VideoMediaKind.IMAGE }
    val audios = result.medias.filter { it.kind == VideoMediaKind.AUDIO }
    val settings = remember { SettingsRepository(context) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val scope = rememberCoroutineScope()
    var slideshowBgm by remember { mutableStateOf(settings.slideshowBgmEnabled) }
    var slideshowState by remember { mutableStateOf<SlideshowUiState?>(null) }
    var slideshowJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val slideshowSupported = images.isNotEmpty() &&
        (result.platform == VideoPlatform.DOUYIN || result.platform == VideoPlatform.KUAISHOU)

    fun startSlideshow() {
        if (slideshowState != null) return
        slideshowState = SlideshowUiState("准备中…", 0f)
        slideshowJob = scope.launch {
            val request = SlideshowComposer.Request(
                title = result.title,
                images = images.map { it.url },
                imageHeaders = images.firstOrNull()?.headers ?: emptyMap(),
                musicUrl = result.musicUrl,
                musicHeaders = result.musicHeaders,
                includeMusic = slideshowBgm && result.musicUrl.isNotBlank(),
            )
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    SlideshowComposer.composeAndSave(context, request) { progress ->
                        mainHandler.post {
                            if (slideshowState != null) {
                                slideshowState = SlideshowUiState(progress.stage, progress.fraction)
                            }
                        }
                    }
                }
            }
            slideshowState = null
            slideshowJob = null
            outcome.fold(
                onSuccess = { r ->
                    val extra = r.message.takeIf { it.isNotBlank() }?.let { "（$it）" } ?: ""
                    Toast.makeText(context, "已保存到 Download/糯糯/：${r.fileName}$extra", Toast.LENGTH_LONG).show()
                },
                onFailure = { e ->
                    if (e is kotlinx.coroutines.CancellationException) {
                        Toast.makeText(context, "已取消合成", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "合成失败：${e.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
                    }
                },
            )
        }
    }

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
                    ActionIconButton(
                        symbol = MiuixIcons.Symbol.Download,
                        contentDescription = "全部下载",
                        tint = MiuixTheme.colorScheme.onSurface,
                        onClick = { viewModel.downloadAllVideoMedia() },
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
                    val bodyText = result.text.trim()
                    // 抖音等平台 title 与 text 相同，避免卡片里重复显示两遍同一长文案
                    if (bodyText.isNotEmpty() && bodyText != result.title.trim()) {
                        Spacer(Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                text = bodyText,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                maxLines = if (expandText) Int.MAX_VALUE else 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (bodyText.length > 90) {
                            TextButton(
                                text = if (expandText) "收起文案" else "展开全文",
                                onClick = { expandText = !expandText },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val cleaned = CaptionCleaner.cleanVideoCaption(result.title, result.text)
                            if (cleaned.text.isBlank()) {
                                Toast.makeText(context, "文案里只有话题标签，没有可复制的正文", Toast.LENGTH_SHORT).show()
                            } else {
                                DirectLinkHelper.copyToClipboard(
                                    context,
                                    cleaned.text,
                                    "已复制文案（自动忽略 ${cleaned.removedTags} 个 # 标签）",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Copy),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("复制文案（自动去#标签）", style = MiuixTheme.textStyles.button)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Copy,
                            contentDescription = "复制标题",
                            size = 40.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.onSurface,
                            background = MiuixTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                DirectLinkHelper.copyToClipboard(context, result.title.trim(), "已复制标题")
                            },
                        )
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Share,
                            contentDescription = "分享文案",
                            size = 40.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.onSurface,
                            background = MiuixTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                val c = CaptionCleaner.cleanVideoCaption(result.title, result.text).text
                                if (c.isBlank()) Toast.makeText(context, "没有正文可分享", Toast.LENGTH_SHORT).show()
                                else runCatching { DirectLinkHelper.shareText(context, c, "分享视频文案") }
                                    .onFailure { Toast.makeText(context, "没有可分享的应用", Toast.LENGTH_SHORT).show() }
                            },
                        )
                        if (result.medias.isNotEmpty()) {
                            ActionIconButton(
                                symbol = MiuixIcons.Symbol.Link,
                                contentDescription = "分享直链",
                                size = 40.dp,
                                iconSize = 20.dp,
                                tint = MiuixTheme.colorScheme.primary,
                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                onClick = { showLinksShare = true },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "主按钮复制正文并剔除 #标签 · 下方图标依次为：复制标题、分享文案、分享直链",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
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

            if (slideshowSupported) {
                item {
                    SlideshowCard(
                        imageCount = images.size,
                        bgmAvailable = result.musicUrl.isNotBlank(),
                        bgmEnabled = slideshowBgm,
                        onBgmChange = {
                            slideshowBgm = it
                            settings.slideshowBgmEnabled = it
                        },
                        busy = slideshowState != null,
                        onStart = { startSlideshow() },
                    )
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
    if (showLinksShare) {
        MediaLinksShareDialog(
            medias = result.medias,
            title = result.title,
            onDismiss = { showLinksShare = false },
            onDownloadMedia = { viewModel.downloadVideoMedia(it) },
        )
    }
    SlideshowProgressDialog(
        state = slideshowState,
        onCancel = {
            slideshowJob?.cancel()
            slideshowJob = null
            slideshowState = null
        },
    )
}

private data class SlideshowUiState(val message: String, val fraction: Float)

@Composable
private fun SlideshowCard(
    imageCount: Int,
    bgmAvailable: Boolean,
    bgmEnabled: Boolean,
    onBgmChange: (Boolean) -> Unit,
    busy: Boolean,
    onStart: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        insideMargin = PaddingValues(14.dp),
    ) {
        Text(
            text = "图文合成轮播视频",
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "按图片顺序每张停留 2.5 秒，用手机本地 MediaCodec 编码 H.264 + AAC 的 MP4，保存到 Download/糯糯/。共 $imageCount 张图片。",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !busy && bgmAvailable) { onBgmChange(!bgmEnabled) }
                .padding(vertical = 4.dp),
        ) {
            Checkbox(
                state = ToggleableState(bgmEnabled && bgmAvailable),
                onClick = { if (!busy && bgmAvailable) onBgmChange(!bgmEnabled) },
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "带背景音乐（作品原声）",
                    style = MiuixTheme.textStyles.body2,
                    color = if (bgmAvailable) MiuixTheme.colorScheme.onSurface
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = if (bgmAvailable) {
                        "关闭后生成无声视频；开启后混入作品原声，原声不足视频时长会循环播放"
                    } else {
                        "没有解析到作品原声，只能生成无声视频"
                    },
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onStart,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(if (busy) "正在合成…" else "合成并保存视频", style = MiuixTheme.textStyles.button)
        }
    }
}

@Composable
private fun SlideshowProgressDialog(
    state: SlideshowUiState?,
    onCancel: () -> Unit,
) {
    OverlayDialog(
        show = state != null,
        title = "正在合成图文视频",
        summary = state?.message ?: "",
        onDismissRequest = null,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Text(
                text = state?.message.orEmpty(),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "进度 ${((state?.fraction ?: 0f) * 100).toInt().coerceIn(0, 100)}%",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            TextButton(
                text = "取消合成",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            )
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
            val fallbackTitle = if (numbered) "第 ${index + 1} 张" else "第 ${index + 1} 个"
            val title = if (media.fileName.isBlank()) fallbackTitle
                else CaptionCleaner.cleanFileName(media.fileName).ifBlank { fallbackTitle }
            val summary = buildString {
                append(labelOf(media))
                if (media.size > 0) append(" · ").append(formatSize(media.size))
                if (media.isHls) append(" · HLS 流")
            }
            ArrowPreference(
                title = title,
                summary = summary,
                startAction = {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = rememberSymbolIcon(
                                when (media.kind) {
                                    VideoMediaKind.VIDEO -> MiuixIcons.Symbol.Play
                                    VideoMediaKind.AUDIO -> MiuixIcons.Symbol.Music1
                                    VideoMediaKind.IMAGE -> MiuixIcons.Symbol.File
                                },
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.primary,
                        )
                    }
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
    var showKernelDialog by remember { mutableStateOf(false) }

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
                SelectionContainer {
                    Text(
                        text = message.ifBlank { "请检查链接是否完整，或者稍后再试。" },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = "返回",
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("重试", style = MiuixTheme.textStyles.button)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    text = "更新 yt-dlp 内核后再重试（网站改版时用）",
                    onClick = { showKernelDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "如果是提示需要登录 / 人机验证，可在下方输入框下方「Cookie 导入」导入 cookies.txt 后再解析。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }

    if (showKernelDialog) {
        KernelUpdateDialog(
            show = showKernelDialog,
            onDismiss = { showKernelDialog = false },
            onKernelChanged = {
                showKernelDialog = false
                onRetry()
            },
        )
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
    val appPrefs = remember { AppPrefs(context) }
    val settings = remember { SettingsRepository(context) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var busyUrl by remember { mutableStateOf<String?>(null) }
    var showFormatShare by remember { mutableStateOf(false) }
    var expandDesc by remember { mutableStateOf(false) }
    var extraSaving by remember { mutableStateOf(false) }
    var showKernelDialog by remember { mutableStateOf(false) }
    var slideshowBgm by remember { mutableStateOf(settings.slideshowBgmEnabled) }
    var slideshowState by remember { mutableStateOf<SlideshowUiState?>(null) }
    var slideshowJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun startSlideshow() {
        if (slideshowState != null || info.images.isEmpty()) return
        slideshowState = SlideshowUiState("准备中…", 0f)
        slideshowJob = scope.launch {
            val request = SlideshowComposer.Request(
                title = info.title,
                images = info.images,
                imageHeaders = info.imageHeaders,
                musicUrl = info.musicUrl,
                musicHeaders = info.musicHeaders,
                includeMusic = slideshowBgm && info.musicUrl.isNotBlank(),
            )
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    SlideshowComposer.composeAndSave(context, request) { progress ->
                        mainHandler.post {
                            if (slideshowState != null) {
                                slideshowState = SlideshowUiState(progress.stage, progress.fraction)
                            }
                        }
                    }
                }
            }
            slideshowState = null
            slideshowJob = null
            outcome.fold(
                onSuccess = { r ->
                    val extra = r.message.takeIf { it.isNotBlank() }?.let { "（$it）" } ?: ""
                    Toast.makeText(context, "已保存到 Download/糯糯/：${r.fileName}$extra", Toast.LENGTH_LONG).show()
                },
                onFailure = { e ->
                    if (e is kotlinx.coroutines.CancellationException) {
                        Toast.makeText(context, "已取消合成", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "合成失败：${e.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
                    }
                },
            )
        }
    }

    fun codecRank(fmt: YtDlpFormat): Int = if (!appPrefs.preferH264) 0 else if (fmt.vcodec.startsWith("avc1") || fmt.ext == "mp4") 1 else 0
    val combined = DirectLinkHelper.sortFormatsByPreference(
        info.formats.filter { it.hasVideo && it.hasAudio }
            .sortedWith(compareByDescending<YtDlpFormat> { codecRank(it) }.thenByDescending { it.height }),
        appPrefs.preferredMaxHeight,
    )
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
                    val siteLogo = ytDlpSiteLogo(info.site)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (siteLogo != null) {
                            Image(
                                painter = painterResource(siteLogo),
                                contentDescription = info.site,
                                modifier = Modifier.size(20.dp),
                                colorFilter = platformLogoColorFilter(siteLogo),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = info.site.ifBlank { "通用引擎" } + if (info.uploader.isNotBlank()) " · ${info.uploader}" else "",
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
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
                    val descText = info.description.trim()
                    if (descText.isNotEmpty() && descText != info.title.trim()) {
                        Spacer(Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                text = descText,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                maxLines = if (expandDesc) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (descText.length > 80) {
                            TextButton(
                                text = if (expandDesc) "收起简介" else "展开简介",
                                onClick = { expandDesc = !expandDesc },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val c = CaptionCleaner.cleanVideoCaption(info.title, info.description)
                            if (c.text.isBlank()) Toast.makeText(context, "文案里只有话题标签，正文为空", Toast.LENGTH_SHORT).show()
                            else DirectLinkHelper.copyToClipboard(context, c.text, "已复制文案（忽略 ${c.removedTags} 个 # 标签）")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Copy),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("复制文案（自动去#标签）", style = MiuixTheme.textStyles.button)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Copy,
                            contentDescription = "复制标题",
                            size = 40.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.onSurface,
                            background = MiuixTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                DirectLinkHelper.copyToClipboard(context, info.title.trim(), "已复制标题")
                            },
                        )
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Link,
                            contentDescription = "分享直链",
                            size = 40.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.primary,
                            background = MiuixTheme.colorScheme.surfaceContainerHigh,
                            onClick = { showFormatShare = true },
                        )
                        ActionIconButton(
                            symbol = MiuixIcons.Symbol.Share,
                            contentDescription = "分享网页链接",
                            size = 40.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.onSurface,
                            background = MiuixTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                runCatching { DirectLinkHelper.shareText(context, info.webpageUrl, "分享视频网页链接") }
                            },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "下方图标依次为：复制标题、分享直链、分享网页链接",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            if (info.images.isNotEmpty()) {
                item { SmallTitle(text = "图文（${info.images.size} 张）") }
                item {
                    SlideshowCard(
                        imageCount = info.images.size,
                        bgmAvailable = info.musicUrl.isNotBlank(),
                        bgmEnabled = slideshowBgm,
                        onBgmChange = {
                            slideshowBgm = it
                            settings.slideshowBgmEnabled = it
                        },
                        busy = slideshowState != null,
                        onStart = { startSlideshow() },
                    )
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

            if (info.subtitles.isNotEmpty() || info.thumbnail.isNotBlank()) {
                item { SmallTitle(text = "字幕与封面（不用下视频也能拿）") }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                        insideMargin = PaddingValues(12.dp),
                    ) {
                        if (info.thumbnail.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("视频封面原图", modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurface)
                                Button(
                                    enabled = !extraSaving,
                                    onClick = {
                                        extraSaving = true
                                        scope.launch {
                                            val r = runCatching {
                                                SubtitleCoverSaver.saveCoverImage(context, info.thumbnail, info.title)
                                            }
                                            extraSaving = false
                                            Toast.makeText(context, r.getOrElse { "封面保存失败：${it.message}" }, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                ) {
                                    Text("下载封面", style = MiuixTheme.textStyles.button)
                                }
                            }
                        }
                        if (info.subtitles.isNotEmpty()) {
                            Text("检测到 ${info.subtitles.size} 种字幕语言，点「下载 SRT」会自动转成通用 srt 字幕并存到 Download/糯糯/字幕/：", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                            info.subtitles.take(10).forEach { sub ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sub.label, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
                                    }
                                    TextButton(
                                        text = if (extraSaving) "保存中…" else "下载 SRT",
                                        enabled = !extraSaving,
                                        onClick = {
                                            extraSaving = true
                                            scope.launch {
                                                val r = runCatching {
                                                    SubtitleCoverSaver.saveSubtitleSrt(
                                                        context = context,
                                                        subtitleUrl = sub.url,
                                                        ext = sub.ext,
                                                        headers = mapOf("User-Agent" to "Mozilla/5.0"),
                                                        baseName = info.title,
                                                        lang = sub.lang,
                                                    )
                                                }
                                                extraSaving = false
                                                Toast.makeText(context, r.getOrElse { "字幕保存失败：${it.message}" }, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (info.formats.isEmpty() && info.images.isEmpty()) {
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
    if (showFormatShare) {
        YtDlpFormatShareDialog(info = info, onDismiss = { showFormatShare = false })
    }
    if (showKernelDialog) {
        KernelUpdateDialog(
            show = showKernelDialog,
            onDismiss = { showKernelDialog = false },
            onKernelChanged = {
                showKernelDialog = false
                Toast.makeText(context, "内核已更新，正在重新解析…", Toast.LENGTH_SHORT).show()
            },
        )
    }
    SlideshowProgressDialog(
        state = slideshowState,
        onCancel = {
            slideshowJob?.cancel()
            slideshowJob = null
            slideshowState = null
        },
    )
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
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = rememberSymbolIcon(
                        if (fmt.hasVideo) MiuixIcons.Symbol.Play else MiuixIcons.Symbol.Music1,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = if (enabled) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        },
        endActions = {
            IconButton(
                onClick = onClick,
                enabled = enabled && !busy,
                modifier = Modifier.size(38.dp),
                minWidth = 38.dp,
                minHeight = 38.dp,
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
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatch by remember { mutableStateOf(false) }
    var batchInput by remember { mutableStateOf("") }

    val filtered = remember(info.entries, query) {
        if (query.isBlank()) info.entries else info.entries.filter {
            it.title.contains(query, ignoreCase = true) || it.uploader.contains(query, ignoreCase = true)
        }
    }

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
            contentPadding = PaddingValues(bottom = 24.dp),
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
                        text = "共 ${info.entries.size} 个条目。点单条可继续解析；也可以勾选多条一起批量解析直链。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (info.entries.size > 3) {
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "搜索合集标题或作者",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(text = "全选当前", onClick = {
                            selected = selected + filtered.map { it.url }
                        },)
                        TextButton(text = "反选", onClick = {
                            val all = filtered.map { it.url }.toSet()
                            selected = (selected + all) - (selected intersect all)
                        },)
                        TextButton(text = "清空", onClick = { selected = emptySet() },)
                    }
                    if (selected.isNotEmpty()) {
                        Button(
                            onClick = {
                                batchInput = selected.joinToString("\n")
                                showBatch = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Text("批量解析所选（${selected.size}）", style = MiuixTheme.textStyles.button)
                        }
                    }
                }
            }
            item { SmallTitle(text = "列表内容（显示 ${filtered.size} / ${info.entries.size}）") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    filtered.forEach { entry ->
                        ArrowPreference(
                            title = entry.title.ifBlank { "未命名条目" },
                            summary = buildString {
                                if (entry.uploader.isNotBlank()) append(entry.uploader).append(" · ")
                                if (entry.duration > 0) append(formatDuration(entry.duration * 1000L)).append(" · ")
                                append(entry.url)
                            },
                            startAction = {
                                Checkbox(
                                    state = ToggleableState(entry.url in selected),
                                    onClick = {
                                        selected = if (entry.url in selected) selected - entry.url else selected + entry.url
                                    },
                                )
                            },
                            onClick = { onOpenEntry(entry.url) },
                        )
                    }
                }
            }
        }
    }

    if (showBatch) {
        BatchResolveDialog(
            show = showBatch,
            initialText = batchInput,
            onDismiss = { showBatch = false },
        )
    }
}

private fun sanitizeFileName(name: String): String {
    return CaptionCleaner.cleanFileName(name).ifBlank { "nuonuo_${System.currentTimeMillis()}" }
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
