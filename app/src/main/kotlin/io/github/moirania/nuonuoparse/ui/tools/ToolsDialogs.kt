/*
 * 糯糯（NuoNuo）- 特色解析工具弹窗（参考 link-downloader 功能，按 Android 架构实现）
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.tools

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.network.video.VideoMedia
import io.github.moirania.nuonuoparse.ui.parse.YtDlpEngine
import io.github.moirania.nuonuoparse.ui.parse.YtDlpFormat
import io.github.moirania.nuonuoparse.ui.parse.YtDlpInfo
import io.github.moirania.nuonuoparse.R
import io.github.moirania.nuonuoparse.ui.components.ActionIconButton
import io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage
import io.github.moirania.nuonuoparse.util.CaptionCleaner
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Download
import io.github.moirania.nuonuoparse.util.CookieStore
import io.github.moirania.nuonuoparse.util.DirectLinkHelper
import io.github.moirania.nuonuoparse.util.KernelUpdater
import io.github.moirania.nuonuoparse.util.WebSniffer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.io.FileOutputStream

@Composable
private fun T(text: String, primary: Boolean = false, small: Boolean = false, bold: Boolean = false) {
    Text(
        text = text,
        style = if (small) MiuixTheme.textStyles.footnote1 else MiuixTheme.textStyles.body2,
        color = if (primary) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}

@Composable
private fun SubT(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

private fun toast(context: android.content.Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private fun saveBitmapToGallery(context: android.content.Context, bitmap: Bitmap, name: String): String {
    val clean = name.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").take(60).ifBlank { "qr" }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$clean.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/糯糯")
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values
        ) ?: throw IllegalStateException("无法写入相册")
        context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            ?: throw IllegalStateException("写入图片失败")
        return "相册/Pictures/糯糯"
    }
    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "糯糯").apply { mkdirs() }
    val file = File(dir, "$clean.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return file.absolutePath
}

@Composable
fun QrShareDialog(
    content: String,
    title: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val qr = remember(content) { DirectLinkHelper.createQrBitmap(content, 720) }
    var zoom by remember { mutableStateOf(false) }

    OverlayDialog(
        show = true,
        title = title,
        summary = "手机扫码即可打开或复制这条链接",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (qr != null) {
                Box(
                    modifier = Modifier
                        .size(if (zoom) 280.dp else 210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(androidx.compose.ui.graphics.Color.White)
                        .clickable { zoom = !zoom }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = qr.asImageBitmap(),
                        contentDescription = "链接二维码",
                        modifier = Modifier.size(if (zoom) 260.dp else 194.dp),
                    )
                }
                SubT(if (zoom) "点二维码还原小图" else "点二维码放大，再放大一次可还原")
                Button(
                    onClick = {
                        runCatching {
                            val path = saveBitmapToGallery(context, qr, title)
                            toast(context, "二维码已保存到 $path")
                        }.onFailure { toast(context, "保存失败：${it.message}") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("保存二维码到相册", style = MiuixTheme.textStyles.button)
                }
            } else {
                T("链接太长，二维码放不下（最多约 2000 字符），请直接复制链接分享。", primary = true)
            }
            TextButton(text = "复制链接", onClick = {
                DirectLinkHelper.copyToClipboard(context, content)
            }, modifier = Modifier.fillMaxWidth(),)
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
}

@Composable
private fun ShareActionsRow(
    label: String,
    summary: String,
    url: String,
    headers: Map<String, String>,
    fileName: String,
    context: android.content.Context,
    onShowQr: (String) -> Unit,
    onDownload: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = summary, style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ActionIconButton(
                    symbol = MiuixIcons.Symbol.Copy,
                    contentDescription = "复制直链",
                    size = 36.dp,
                    iconSize = 18.dp,
                    tint = MiuixTheme.colorScheme.onSurface,
                    background = MiuixTheme.colorScheme.surfaceContainerHigh,
                    onClick = { DirectLinkHelper.copyToClipboard(context, url, "已复制直链（有时效，请尽快下载）") },
                )
                ActionIconButton(
                    symbol = MiuixIcons.Symbol.Share,
                    contentDescription = "分享直链",
                    size = 36.dp,
                    iconSize = 18.dp,
                    tint = MiuixTheme.colorScheme.onSurface,
                    background = MiuixTheme.colorScheme.surfaceContainerHigh,
                    onClick = {
                        runCatching { DirectLinkHelper.shareDirectLink(context, url, "分享视频直链给别人") }
                            .onFailure { toast(context, "没有可分享的应用") }
                    },
                )
                ActionIconButton(
                    iconRes = R.drawable.ic_qr_code,
                    contentDescription = "二维码分享",
                    size = 36.dp,
                    iconSize = 19.dp,
                    tint = MiuixTheme.colorScheme.onSurface,
                    background = MiuixTheme.colorScheme.surfaceContainerHigh,
                    onClick = { onShowQr(url) },
                )
                ActionIconButton(
                    symbol = MiuixIcons.Symbol.Download,
                    contentDescription = "下载该直链",
                    size = 36.dp,
                    iconSize = 18.dp,
                    tint = MiuixTheme.colorScheme.primary,
                    background = MiuixTheme.colorScheme.surfaceContainerHigh,
                    onClick = onDownload,
                )
            }
        }
        HorizontalDivider()
    }
}

/**
 * 把链接解析成可直接访问的媒体直链，并支持复制、系统分享、生成二维码分享和直接下载。
 * 默认优先列出「自带声音」的格式，分享给别人打开后即有画面也有声音。
 */
@Composable
fun DirectLinkDialog(
    show: Boolean,
    initialUrl: String,
    onDismiss: () -> Unit,
    onOpenDownloads: () -> Unit = {},
) {
    if (!show) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<YtDlpInfo?>(null) }
    var onlyWithAudio by remember { mutableStateOf(true) }
    var qrUrl by remember { mutableStateOf<String?>(null) }
    val prefs = remember { io.github.moirania.nuonuoparse.AppPrefs(context) }

    fun runResolve(raw: String) {
        val u = DirectLinkHelper.extractUrls(raw).firstOrNull() ?: raw.trim()
        unsupportedLinkMessage(raw)?.let {
            error = it
            return
        }
        if (!u.startsWith("http")) {
            error = "请填入以 http:// 或 https:// 开头的链接"
            return
        }
        urlText = raw
        loading = true
        error = null
        info = null
        scope.launch {
            val r = YtDlpEngine.extract(
                context, u,
                cookie = CookieStore.header(context),
                cookieFile = CookieStore.activeCookieFilePath(context),
            )
            loading = false
            r.fold(
                onSuccess = { i ->
                    if (i.formats.isEmpty()) {
                        error = if (i.entries.isNotEmpty()) {
                            "这是一个播放列表（共 ${i.entries.size} 项），请用首页的批量解析功能处理列表链接。"
                        } else "没有解析到可分享的媒体直链，可能需要登录 Cookie 或该网站不支持。"
                    } else {
                        info = i
                    }
                },
                onFailure = { e ->
                    error = e.message ?: "解析失败，请检查链接或网络环境"
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        if (initialUrl.isNotBlank()) runResolve(initialUrl)
    }

    OverlayDialog(
        show = show,
        title = "链接解析成直链 · 分享",
        summary = "把网页视频链接解析成 mp4/m3u8 直链，发给朋友直接打开",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextField(
                value = urlText,
                onValueChange = { urlText = it },
                modifier = Modifier.fillMaxWidth(),
                label = "粘贴视频链接或含链接的文案",
                useLabelAsPlaceholder = true,
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "从剪贴板粘贴", onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (!clip.isNullOrBlank()) urlText = clip else toast(context, "剪贴板是空的")
                },)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { runResolve(urlText) },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(if (loading) "解析中…" else "解析成直链", style = MiuixTheme.textStyles.button)
                }
            }

            error?.let { T(it, primary = true) }

            info?.let { data ->
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(text = data.title.ifBlank { "解析结果" }, style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                SubT("共 ${data.formats.size} 个格式 · 直链通常有时效（几分钟到数小时），分享后请尽快打开下载，过期重新解析即可")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        text = if (onlyWithAudio) "当前：只看含声音格式（点此显示全部）" else "当前：显示全部格式（点此只留含声音）",
                        onClick = { onlyWithAudio = !onlyWithAudio },
                    )
                }

                val progressive = data.formats.filter { it.hasVideo && it.hasAudio }
                val audioOnly = data.formats.filter { !it.hasVideo && it.hasAudio }
                val videoOnly = data.formats.filter { it.hasVideo && !it.hasAudio }

                val visible: List<YtDlpFormat> = if (onlyWithAudio) {
                    DirectLinkHelper.sortFormatsByPreference(progressive, prefs.preferredMaxHeight).take(12)
                } else {
                    DirectLinkHelper.sortFormatsByPreference(progressive, prefs.preferredMaxHeight).take(10) +
                        audioOnly.take(4) + videoOnly.take(12)
                }

                fun startDownload(fmt: YtDlpFormat) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val ext = fmt.ext.ifBlank { "mp4" }
                        val name = cleanName(data.title.ifBlank { "nuonuo_${System.currentTimeMillis()}" }) + "." + ext
                        runCatching {
                            DownloadManagerHolder.get(context).enqueue(
                                url = fmt.url,
                                fileName = name,
                                headers = fmt.httpHeaders,
                                size = if (fmt.filesize > 0) fmt.filesize else -1L,
                                platform = "direct_link",
                            )
                        }.onSuccess {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                toast(context, "已加入下载")
                                onOpenDownloads()
                            }
                        }.onFailure { e ->
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                toast(context, "加入下载失败：${e.message}")
                            }
                        }
                    }
                }

                visible.forEach { fmt ->
                    ShareActionsRow(
                        label = DirectLinkHelper.formatLabel(fmt) + if (fmt.protocol.contains("m3u8")) " · HLS" else "",
                        summary = if (fmt.filesize > 0) io.github.moirania.nuonuoparse.ui.components.formatSize(fmt.filesize) else "大小未知 · 点击下载走高速下载器",
                        url = fmt.url,
                        headers = fmt.httpHeaders,
                        fileName = data.title,
                        context = context,
                        onShowQr = { qrUrl = it },
                        onDownload = { startDownload(fmt) },
                    )
                }
                if (visible.isEmpty()) {
                    T("当前筛选下没有格式，点上方切换「显示全部格式」看看。", primary = true)
                }
            }

            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }

    qrUrl?.let { QrShareDialog(content = it, title = "视频直链二维码", onDismiss = { qrUrl = null }) }
}

@Composable
fun MediaLinksShareDialog(
    medias: List<VideoMedia>,
    title: String,
    onDismiss: () -> Unit,
    onDownloadMedia: (VideoMedia) -> Unit,
) {
    val context = LocalContext.current
    var qrUrl by remember { mutableStateOf<String?>(null) }

    OverlayDialog(
        show = true,
        title = "分享解析出的直链",
        summary = title,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SubT("直链有时效与防盗链要求，第三方 App 直接打开可能提示 403 或过期。分享后请记得提醒对方尽快下载，二维码适合当面扫码立即保存。")
            medias.take(30).forEachIndexed { index, media ->
                ShareActionsRow(
                    label = media.fileName.ifBlank { "${media.quality.ifBlank { "文件" }} · 第 ${index + 1} 项" },
                    summary = media.quality + if (media.audioUrl.isNotBlank()) " · 音视频分离（分享单轨链接无声）" else "",
                    url = media.url,
                    headers = media.headers,
                    fileName = media.fileName,
                    context = context,
                    onShowQr = { qrUrl = it },
                    onDownload = {
                        onDownloadMedia(media)
                        onDismiss()
                    },
                )
            }
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
    qrUrl?.let { QrShareDialog(content = it, title = "媒体直链二维码", onDismiss = { qrUrl = null }) }
}

/** 把 yt-dlp 已解析出的全部清晰度导出为直链分享列表。 */
@Composable
fun YtDlpFormatShareDialog(
    info: YtDlpInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var qrUrl by remember { mutableStateOf<String?>(null) }
    val prefs = remember { io.github.moirania.nuonuoparse.AppPrefs(context) }

    OverlayDialog(
        show = true,
        title = "分享当前视频直链",
        summary = "直链一般有时效，分享给别人请尽快下载",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val sorted = DirectLinkHelper.sortFormatsByPreference(
                info.formats.sortedWith(compareByDescending<YtDlpFormat> { it.hasAudio }), prefs.preferredMaxHeight,
            )
            sorted.take(30).forEach { fmt ->
                ShareActionsRow(
                    label = DirectLinkHelper.formatLabel(fmt),
                    summary = if (fmt.filesize > 0) io.github.moirania.nuonuoparse.ui.components.formatSize(fmt.filesize) else "大小未知",
                    url = fmt.url,
                    headers = fmt.httpHeaders,
                    fileName = info.title,
                    context = context,
                    onShowQr = { qrUrl = it },
                    onDownload = { toast(context, "请在结果页点击对应格式的下载按钮（音视频分离会自动合轨）") },
                )
            }
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
    qrUrl?.let { QrShareDialog(content = it, title = "视频直链二维码", onDismiss = { qrUrl = null }) }
}

private data class BatchItem(
    val url: String,
    val status: String = "等待解析",
    val info: YtDlpInfo? = null,
    val error: String? = null,
)

@Composable
fun BatchResolveDialog(
    show: Boolean,
    initialText: String,
    onDismiss: () -> Unit,
) {
    if (!show) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember(initialText) { mutableStateOf(initialText) }
    var items by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var expandedUrl by remember { mutableStateOf<String?>(null) }
    var qrUrl by remember { mutableStateOf<String?>(null) }

    OverlayDialog(
        show = show,
        title = "批量链接解析",
        summary = "一次粘贴多条视频链接，逐个解析并汇总可分享的直链",
        onDismissRequest = { if (!running) onDismiss() },
    ) {
        Column(
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (items.isEmpty()) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "每行粘贴一个链接，或一次粘贴多段分享文案",
                    useLabelAsPlaceholder = true,
                    minLines = 4,
                    maxLines = 7,
                )
                TextButton(
                    text = "填入剪贴板全部链接",
                    onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (clip.isNotBlank()) input = clip else toast(context, "剪贴板是空的")
                    },
                )
                Button(
                    onClick = {
                        val urls = DirectLinkHelper.extractUrls(input).take(30)
                        if (urls.isEmpty()) {
                            toast(context, "没有识别到 http(s) 链接")
                            return@Button
                        }
                        if (DirectLinkHelper.extractUrls(input).size > 30) {
                            toast(context, "单次最多批量解析 30 条，已取前 30 条")
                        }
                        val initial = urls.map { BatchItem(it) }
                        items = initial
                        running = true
                        job = scope.launch {
                            for (index in initial.indices) {
                                if (!isActive) break
                                items = items.mapIndexed { i, b -> if (i == index) b.copy(status = "正在解析…") else b }
                                val u = initial[index].url
                                val unsupportedMsg = unsupportedLinkMessage(u)
                                val r = if (unsupportedMsg != null) {
                                    Result.failure<YtDlpInfo>(IllegalArgumentException(unsupportedMsg))
                                } else YtDlpEngine.extract(
                                    context, u,
                                    cookie = CookieStore.header(context),
                                    cookieFile = CookieStore.activeCookieFilePath(context),
                                )
                                items = items.mapIndexed { i, b ->
                                    if (i != index) b else r.fold(
                                        onSuccess = { info -> b.copy(status = "解析成功", info = info, error = null) },
                                        onFailure = { e -> b.copy(status = "解析失败", error = e.message ?: "失败") },
                                    )
                                }
                                delay(600)
                            }
                            running = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("开始批量解析", style = MiuixTheme.textStyles.button)
                }
            } else {
                val okCount = items.count { it.info != null }
                val failCount = items.count { it.error != null }
                T("共 ${items.size} 条 · 成功 $okCount · 失败 $failCount${if (running) "（解析中…）" else ""}", primary = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        text = "复制全部直链",
                        onClick = {
                            val text = buildBatchExportText(items)
                            if (text.isBlank()) toast(context, "还没有成功的结果") else DirectLinkHelper.copyToClipboard(context, text, "已复制全部成功结果")
                        },
                    )
                    TextButton(
                        text = "分享全部",
                        onClick = {
                            val text = buildBatchExportText(items)
                            if (text.isBlank()) toast(context, "还没有成功的结果")
                            else runCatching { DirectLinkHelper.shareDirectLink(context, text, "分享批量解析结果") }
                        },
                    )
                    if (running) {
                        TextButton(
                            text = "停止",
                            onClick = {
                                job?.cancel()
                                running = false
                                items = items.map { if (it.status == "正在解析…") it.copy(status = "已取消") else it }
                            },
                        )
                    } else {
                        TextButton(
                            text = "重新输入",
                            onClick = { items = emptyList() },
                        )
                    }
                }

                items.forEach { item ->
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
                        Text(text = item.info?.title?.ifBlank { item.url } ?: item.url,
                            style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(text = item.status + (item.error?.let { "：$it" } ?: "") +
                            (item.info?.let { "（${it.formats.size} 个格式）" } ?: ""),
                            style = MiuixTheme.textStyles.footnote1,
                            color = if (item.error != null) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary)
                        if (item.info != null) {
                            val expanded = expandedUrl == item.url
                            TextButton(
                                text = if (expanded) "收起直链" else "展开可选直链并分享",
                                onClick = { expandedUrl = if (expanded) null else item.url },
                            )
                            if (expanded) {
                                item.info.formats.filter { it.hasVideo && it.hasAudio }
                                    .sortedByDescending { it.height }.take(6).forEach { fmt ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SubT("${fmt.height}p · ${fmt.ext.uppercase()}")
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ActionIconButton(
                                                symbol = MiuixIcons.Symbol.Copy,
                                                contentDescription = "复制直链",
                                                size = 32.dp,
                                                iconSize = 17.dp,
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                                onClick = { DirectLinkHelper.copyToClipboard(context, fmt.url, "已复制直链") },
                                            )
                                            ActionIconButton(
                                                symbol = MiuixIcons.Symbol.Share,
                                                contentDescription = "分享直链",
                                                size = 32.dp,
                                                iconSize = 17.dp,
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                                onClick = {
                                                    runCatching { DirectLinkHelper.shareDirectLink(context, fmt.url) }
                                                },
                                            )
                                            ActionIconButton(
                                                iconRes = R.drawable.ic_qr_code,
                                                contentDescription = "二维码分享",
                                                size = 32.dp,
                                                iconSize = 18.dp,
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                background = MiuixTheme.colorScheme.surfaceContainerHigh,
                                                onClick = { qrUrl = fmt.url },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!running) {
                TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
            }
        }
    }
    qrUrl?.let { QrShareDialog(content = it, title = "批量解析直链", onDismiss = { qrUrl = null }) }
}

private fun buildBatchExportText(items: List<BatchItem>): String {
    val lines = items.mapNotNull { item ->
        val info = item.info ?: return@mapNotNull null
        val best = info.formats.filter { it.hasVideo && it.hasAudio }.maxByOrNull { it.height }
            ?: info.formats.firstOrNull() ?: return@mapNotNull null
        "${info.title.ifBlank { item.url }}\n${best.url}"
    }
    return lines.joinToString("\n\n")
}

private fun bestUrl(fmt: YtDlpFormat) = fmt.url

@Composable
fun WebSniffDialog(
    show: Boolean,
    initialUrl: String,
    onDismiss: () -> Unit,
) {
    if (!show) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var activePageUrl by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("输入网页播放地址后点「开始嗅探」") }
    var running by remember { mutableStateOf(false) }
    val found = remember { mutableStateListOf<String>() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var qrUrl by remember { mutableStateOf<String?>(null) }

    fun recordUrl(raw: String?) {
        if (raw.isNullOrBlank()) return
        val list = WebSniffer.normalizeAndDedup(listOf(raw), activePageUrl ?: urlText)
        list.forEach { u -> if (u !in found) found.add(u) }
    }

    fun startSniff(raw: String) {
        val u = DirectLinkHelper.extractUrls(raw).firstOrNull() ?: raw.trim()
        if (!u.startsWith("http")) {
            toast(context, "请填写以 http 开头的网页地址")
            return
        }
        webViewRef?.stopLoading()
        urlText = u
        activePageUrl = u
        found.clear()
        running = true
        status = "正在读取网页源码…"
        scope.launch {
            try {
                val fromHtml = WebSniffer.sniffHtmlOnce(u)
                fromHtml.forEach { recordUrl(it) }
                status = "源码找到 ${found.size} 个媒体地址；已同时在后台浏览器中监听播放器请求（约 18 秒）…"
            } catch (e: Exception) {
                status = "直接读取源码失败（${e.message ?: "网络异常"}），改用内置浏览器加载监听…"
            }
        }
    }

    LaunchedEffect(activePageUrl) {
        if (activePageUrl != null) {
            var left = 18
            while (left > 0 && running) {
                delay(1000)
                left--
                if (left == 12 && found.isEmpty()) status = "播放器可能还在等用户点击播放：已在内置浏览器尝试静音播放，继续监听到第 18 秒…"
            }
            if (running) {
                running = false
                status = if (found.isEmpty()) {
                    "这次没嗅探到公开视频地址。该网页可能有登录墙/人机验证，或视频受 DRM 加密保护。"
                } else {
                    "嗅探结束，共捕获 ${found.size} 个候选地址。HLS（.m3u8）会直接交给下载器合并下载。"
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { webViewRef?.stopLoading(); webViewRef?.destroy() }
            webViewRef = null
        }
    }

    OverlayDialog(
        show = show,
        title = "网页资源嗅探",
        summary = "适合没有专门适配的网站，从网页源码和网络请求里找视频",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextField(
                value = urlText,
                onValueChange = { urlText = it },
                modifier = Modifier.fillMaxWidth(),
                label = "输入包含视频的网页 URL",
                useLabelAsPlaceholder = true,
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { startSniff(urlText) },
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (running) "停止并查看结果" else "开始嗅探", style = MiuixTheme.textStyles.button)
                }
            }
            T(status, small = true)
            SubT("说明：只分析公开网络请求，不破解 DRM 加密视频，也不绕过滑块/验证码。部分网页需要先在浏览器里手动点一下播放键才会发出视频请求。")
            if (found.isNotEmpty()) {
                Row {
                    TextButton(text = "复制全部链接", onClick = {
                        DirectLinkHelper.copyToClipboard(context, found.joinToString("\n"), "已复制全部嗅探结果")
                    },)
                }
                found.forEach { u ->
                    val kind = when {
                        u.substringBefore('?').endsWith(".m3u8") -> "HLS 视频流 (m3u8)"
                        u.substringBefore('?').endsWith(".mpd") -> "DASH 视频流 (mpd)"
                        else -> "MP4 / 直链媒体"
                    }
                    ShareActionsRow(
                        label = kind,
                        summary = u.take(72) + if (u.length > 72) "…" else "",
                        url = u,
                        headers = mapOf("User-Agent" to WebSniffer.MOBILE_UA, "Referer" to (activePageUrl ?: "")),
                        fileName = "sniff_${System.currentTimeMillis()}",
                        context = context,
                        onShowQr = { qrUrl = it },
                        onDownload = {
                            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                val ext = if (u.substringBefore('?').endsWith(".m3u8")) "mp4" else "mp4"
                                val name = "sniff_${System.currentTimeMillis()}.${ext}"
                                runCatching {
                                    DownloadManagerHolder.get(context).enqueue(
                                        url = u,
                                        fileName = name,
                                        headers = mapOf("User-Agent" to WebSniffer.MOBILE_UA, "Referer" to (activePageUrl ?: "")),
                                        size = -1L,
                                        platform = "web_sniff",
                                    )
                                }.onFailure {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        toast(context, "加入下载失败：${it.message}")
                                    }
                                }
                            }
                        },
                    )
                }
            }

            // 后台隐形 WebView（保持 4dp 附着在窗口上保证播放器与脚本正常执行）
            val pageToLoad = activePageUrl
            if (pageToLoad != null) {
                AndroidView(
                    modifier = Modifier.size(4.dp).alpha(0.01f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(40, 40)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            @Suppress("DEPRECATION")
                            settings.allowFileAccess = false
                            settings.mediaPlaybackRequiresUserGesture = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse? {
                                    recordUrl(request?.url?.toString())
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript(
                                        "(function(){try{var v=document.querySelector('video');if(v){v.muted=true;v.play().catch(function(){});}return Array.from(document.querySelectorAll('video,source')).map(function(e){return e.currentSrc||e.src||'';}).join('\\n');}catch(e){return '';}})()",
                                    ) { value ->
                                        val cleaned = value?.trim('"')?.replace("\\u002F", "/")?.replace("\\/", "/")?.replace("\\n", "\n")
                                        cleaned?.lines()?.forEach { recordUrl(it) }
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(pageToLoad)
                        }
                    },
                    update = { view ->
                        if (view.tag != pageToLoad) {
                            view.tag = pageToLoad
                            view.loadUrl(pageToLoad)
                        }
                    },
                )
            }

            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
    qrUrl?.let { QrShareDialog(content = it, title = "嗅探到的资源链接", onDismiss = { qrUrl = null }) }
}

@Composable
fun CookieManageDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    if (!show) return
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    var netscapeText by remember { mutableStateOf("") }
    var cookieHeader by remember { mutableStateOf(CookieStore.header(context)) }
    var domain by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching { CookieStore.importFromUri(context, uri) }
                .onSuccess { count ->
                    revision++
                    message = "已从文件导入 $count 条 Cookie（保存为 cookies.txt）"
                    toast(context, message!!)
                }
                .onFailure {
                    message = "导入失败：${it.message}"
                    toast(context, message!!)
                }
        }
    }

    OverlayDialog(
        show = show,
        title = "网站 Cookie 管理（yt-dlp）",
        summary = "解决 YouTube、X、TikTok 等提示需要登录或人机验证的问题",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val fileCount = remember(revision) { CookieStore.countFileCookies(context) }
            val headerLen = remember(revision) { CookieStore.header(context).length }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    T("当前状态：cookies.txt 有 $fileCount 条 Cookie；请求头 Cookie 长度 $headerLen 字符", primary = true)
                    SubT("Cookie 只存在你手机的私有目录中，仅解析时随请求发给对应网站，不会上传。解析时会同时带上已导入的 cookies.txt 与 Cookie 请求头。")
                }
            }

            T("方式一：导入浏览器插件导出的 cookies.txt（最推荐）", bold = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { runCatching { filePicker.launch("*/*") } },
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("选择 cookies.txt 文件", style = MiuixTheme.textStyles.button)
                }
            }
            SubT("电脑浏览器安装 Get cookies.txt LOCALLY 等扩展后导出对应网站即可。粘贴文本也可以：")
            TextField(
                value = netscapeText,
                onValueChange = { netscapeText = it },
                modifier = Modifier.fillMaxWidth(),
                label = "粘贴 Netscape cookies.txt 内容",
                useLabelAsPlaceholder = true,
                minLines = 2,
                maxLines = 4,
            )
            TextButton(text = "保存上面的 cookies.txt 文本", onClick = {
                runCatching { CookieStore.saveCookiesTxtText(context, netscapeText) }
                    .onSuccess { revision++; message = "已保存 $it 条 Cookie"; toast(context, "已保存 $it 条 Cookie") }
                    .onFailure { message = it.message; toast(context, it.message ?: "格式不正确") }
            }, modifier = Modifier.fillMaxWidth(),)

            HorizontalDivider()
            T("方式二：直接粘贴浏览器 Cookie 字符串", bold = true)
            TextField(
                value = domain,
                onValueChange = { domain = it },
                modifier = Modifier.fillMaxWidth(),
                label = "网站域名（选填，例如 youtube.com）",
                useLabelAsPlaceholder = true,
                singleLine = true,
            )
            TextField(
                value = cookieHeader,
                onValueChange = { cookieHeader = it },
                modifier = Modifier.fillMaxWidth(),
                label = "Cookie 字符串（name=value; ...）",
                useLabelAsPlaceholder = true,
                minLines = 2,
                maxLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "存为请求头 Cookie", onClick = {
                    CookieStore.saveHeader(context, cookieHeader)
                    revision++
                    toast(context, "Cookie 请求头已保存")
                }, modifier = Modifier.weight(1f),)
                TextButton(text = "按域名写入 txt", onClick = {
                    runCatching { CookieStore.appendHeaderAsNetscape(context, cookieHeader, domain) }
                        .onSuccess { revision++; toast(context, "已合并写入 cookies.txt，当前共 $it 条") }
                        .onFailure { toast(context, it.message ?: "写入失败") }
                }, modifier = Modifier.weight(1f),)
            }
            TextButton(text = "清空全部 yt-dlp Cookie", onClick = {
                CookieStore.clear(context)
                cookieHeader = ""
                revision++
                toast(context, "已清空 yt-dlp 网站 Cookie（不影响网盘账号）")
            }, modifier = Modifier.fillMaxWidth(),)
            message?.let { T(it, small = true) }
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
}

@Composable
fun KernelUpdateDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onKernelChanged: () -> Unit = {},
) {
    if (!show) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var runtimeVersion by remember { mutableStateOf("读取中…") }
    var runtimeOnline by remember { mutableStateOf(false) }
    var latest by remember { mutableStateOf<KernelUpdater.KernelRelease?>(null) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var status by remember { mutableStateOf<String?>(null) }

    fun refreshRuntime() {
        scope.launch {
            val (v, online) = YtDlpEngine.kernelVersion(context)
            runtimeVersion = v
            runtimeOnline = online
        }
    }
    LaunchedEffect(Unit) { refreshRuntime() }

    OverlayDialog(
        show = show,
        title = "解析内核（yt-dlp）在线更新",
        summary = "网站改版不用等 App 发新版，内核更新自带 SHA-256 校验",
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        Column(
            modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            T("当前生效版本：$runtimeVersion（${if (runtimeOnline) "在线内核" else "APK 内置内核"}）", primary = true)
            SubT("内置版本：${KernelUpdater.BUILT_IN_VERSION} · Python 3.13 · 在线内核下载自 PyPI 官方源，安装前严格比对 PyPI 公布的 SHA-256，加载失败会自动回退内置版。")

            if (busy) {
                LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                T("正在处理… ${(progress * 100).toInt()}%", small = true)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true
                        status = null
                        scope.launch {
                            try {
                                val rel = KernelUpdater.checkLatest()
                                latest = rel
                                status = if (rel.version == runtimeVersion) {
                                    "最新版本就是 ${rel.version}，当前已经是最新。"
                                } else {
                                    "发现 PyPI 最新稳定版：${rel.version}（包大小约 ${"%.1f".format(rel.size / 1024.0 / 1024.0)} MB）"
                                }
                            } catch (e: Exception) {
                                status = "检查失败：${e.message ?: "网络异常"}（国内网络访问 PyPI 可能需要良好网络环境）"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("检查最新内核", style = MiuixTheme.textStyles.button)
                }
                val rel = latest
                if (rel != null) {
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy = true
                            status = null
                            scope.launch {
                                try {
                                    KernelUpdater.downloadAndInstall(context, rel) { p -> progress = p * 0.9f }
                                    val (loadedV, online) = YtDlpEngine.kernelVersion(context)
                                    progress = 1f
                                    if (online && loadedV == rel.version) {
                                        status = "内核已成功更新到 $loadedV，并已立即生效！"
                                        toast(context, "yt-dlp 内核已更新到 $loadedV")
                                        onKernelChanged()
                                    } else {
                                        YtDlpEngine.restoreBuiltInKernel(context)
                                        status = "新内核加载异常（返回版本 $loadedV），已自动回退到内置安全版本。"
                                    }
                                } catch (e: Exception) {
                                    YtDlpEngine.restoreBuiltInKernel(context)
                                    YtDlpEngine.kernelVersion(context)
                                    status = "更新失败：${e.message ?: "未知错误"}（已保持内置可用内核）"
                                } finally {
                                    busy = false
                                    refreshRuntime()
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("更新到 ${rel.version}", style = MiuixTheme.textStyles.button)
                    }
                }
            }

            if (runtimeOnline) {
                TextButton(
                    text = "恢复为 APK 内置版本（${KernelUpdater.BUILT_IN_VERSION}）",
                    onClick = {
                        if (busy) return@TextButton
                        busy = true
                        scope.launch {
                            YtDlpEngine.restoreBuiltInKernel(context)
                            refreshRuntime()
                            status = "已恢复使用 APK 内置的 yt-dlp 内核。"
                            busy = false
                            onKernelChanged()
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            status?.let { T(it, primary = it.startsWith("内核已成功") || it.startsWith("发现")) }
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth(),)
        }
    }
}

private fun cleanName(name: String): String =
    CaptionCleaner.cleanFileName(name).ifBlank { "video" }
