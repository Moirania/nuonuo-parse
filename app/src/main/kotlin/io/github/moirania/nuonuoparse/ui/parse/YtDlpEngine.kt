/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.parse

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import io.github.moirania.nuonuoparse.util.CookieStore
import io.github.moirania.nuonuoparse.util.KernelUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** yt-dlp 返回的一个可下载格式。 */
data class YtDlpFormat(
    val url: String,
    val ext: String,
    val height: Int,
    val width: Int,
    val fps: Double,
    val filesize: Long,
    val formatNote: String,
    val formatId: String,
    val hasVideo: Boolean,
    val hasAudio: Boolean,
    val protocol: String,
    val vcodec: String = "",
    val httpHeaders: Map<String, String>,
)

data class YtDlpEntry(
    val title: String,
    val url: String,
    val uploader: String,
    val duration: Int,
)

data class YtDlpSubtitle(
    val lang: String,
    val label: String,
    val url: String,
    val ext: String,
    val auto: Boolean,
)

data class YtDlpInfo(
    val kind: String,
    val title: String,
    val description: String = "",
    val tags: List<String> = emptyList(),
    val subtitles: List<YtDlpSubtitle> = emptyList(),
    val site: String,
    val uploader: String,
    val duration: Int,
    val thumbnail: String,
    val webpageUrl: String,
    val formats: List<YtDlpFormat>,
    val entries: List<YtDlpEntry>,
    /** 图文/图片帖的图片直链（TikTok 图片帖等；普通视频为空） */
    val images: List<String> = emptyList(),
    val imageHeaders: Map<String, String> = emptyMap(),
    /** 作品原声 / 背景音乐直链（TikTok 图片帖用于合成轮播视频） */
    val musicUrl: String = "",
    val musicHeaders: Map<String, String> = emptyMap(),
)

/** 通用解析（yt-dlp）引擎：通过 Chaquopy 调用应用内置的 Python 与 yt-dlp。 */
object YtDlpEngine {

    @Volatile
    private var started = false

    @Volatile
    private var broken = false

    private val callLock = Any()

    @Synchronized
    private fun ensureStarted(context: Context) {
        if (started) return
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(context.applicationContext))
        }
        started = true
    }

    fun isAvailable(context: Context): Boolean {
        if (broken) return false
        return runCatching {
            ensureStarted(context)
            true
        }.getOrElse {
            broken = true
            false
        }
    }

    suspend fun extract(
        context: Context,
        url: String,
        cookie: String = "",
        cookieFile: String = "",
    ): Result<YtDlpInfo> = withContext(Dispatchers.IO) {
        runCatching {
            ensureStarted(context)
            synchronized(callLock) {
                val module = Python.getInstance().getModule("nuonuo_ytdlp")
                val coreDir = KernelUpdater.activeCoreDirOrEmpty(context)
                val raw = module.callAttr("extract", url, cookie, cookieFile, coreDir).toString()
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("error").ifBlank { "解析失败，请检查链接" })
                }
                parseInfo(json)
            }
        }
    }

    /** 当前实际加载的 yt-dlp 版本（version to 是否为在线覆盖内核）。 */
    suspend fun kernelVersion(context: Context): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            ensureStarted(context)
            synchronized(callLock) {
                val module = Python.getInstance().getModule("nuonuo_ytdlp")
                val raw = module.callAttr("kernel_version", KernelUpdater.activeCoreDirOrEmpty(context)).toString()
                val parts = raw.split('|')
                (parts.getOrElse(0) { KernelUpdater.BUILT_IN_VERSION }) to (parts.getOrNull(1) == "1")
            }
        }.getOrDefault(KernelUpdater.BUILT_IN_VERSION to false)
    }

    suspend fun restoreBuiltInKernel(context: Context): Boolean = withContext(Dispatchers.IO) {
        KernelUpdater.restoreBuiltIn(context)
        runCatching {
            ensureStarted(context)
            synchronized(callLock) {
                Python.getInstance().getModule("nuonuo_ytdlp").callAttr("reset_to_bundled")
            }
            true
        }.getOrDefault(false)
    }

    private fun parseInfo(json: JSONObject): YtDlpInfo {
        val formats = mutableListOf<YtDlpFormat>()
        val formatArray = json.optJSONArray("formats") ?: JSONArray()
        for (i in 0 until formatArray.length()) {
            val item = formatArray.optJSONObject(i) ?: continue
            val headers = parseHeaders(item.optJSONObject("httpHeaders"))
            formats += YtDlpFormat(
                url = item.optString("url"),
                ext = item.optString("ext"),
                height = item.optInt("height"),
                width = item.optInt("width"),
                fps = item.optDouble("fps", 0.0),
                filesize = item.optLong("filesize"),
                formatNote = item.optString("formatNote"),
                formatId = item.optString("formatId"),
                hasVideo = item.optBoolean("hasVideo"),
                hasAudio = item.optBoolean("hasAudio"),
                protocol = item.optString("protocol"),
                vcodec = item.optString("vcodec"),
                httpHeaders = headers,
            )
        }
        val entries = mutableListOf<YtDlpEntry>()
        val entryArray = json.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until entryArray.length()) {
            val item = entryArray.optJSONObject(i) ?: continue
            val url = item.optString("url")
            if (url.isBlank()) continue
            entries += YtDlpEntry(
                title = item.optString("title"),
                url = url,
                uploader = item.optString("uploader"),
                duration = item.optInt("duration"),
            )
        }
        val subtitles = mutableListOf<YtDlpSubtitle>()
        val subArray = json.optJSONArray("subtitles") ?: JSONArray()
        for (i in 0 until subArray.length()) {
            val item = subArray.optJSONObject(i) ?: continue
            val url = item.optString("url")
            if (url.isBlank()) continue
            subtitles += YtDlpSubtitle(
                lang = item.optString("lang"),
                label = item.optString("label").ifBlank { item.optString("lang") },
                url = url,
                ext = item.optString("ext").ifBlank { "vtt" },
                auto = item.optBoolean("auto"),
            )
        }
        val tags = mutableListOf<String>()
        val tagArray = json.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagArray.length()) {
            val t = tagArray.optString(i)
            if (t.isNotBlank()) tags += t
        }
        val images = mutableListOf<String>()
        val imageArray = json.optJSONArray("images") ?: JSONArray()
        for (i in 0 until imageArray.length()) {
            val url = imageArray.optString(i)
            if (url.isNotBlank()) images += url
        }
        return YtDlpInfo(
            kind = json.optString("kind"),
            title = json.optString("title"),
            description = json.optString("description"),
            tags = tags,
            subtitles = subtitles,
            site = json.optString("site"),
            uploader = json.optString("uploader"),
            duration = json.optInt("duration"),
            thumbnail = json.optString("thumbnail"),
            webpageUrl = json.optString("webpageUrl"),
            formats = formats,
            entries = entries,
            images = images,
            imageHeaders = parseHeaders(json.optJSONObject("imageHeaders")),
            musicUrl = json.optString("musicUrl"),
            musicHeaders = parseHeaders(json.optJSONObject("musicHeaders")),
        )
    }

    private fun parseHeaders(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key)
                if (value.isNotEmpty()) put(key, value)
            }
        }
    }
}

sealed interface GenericState {
    data object Idle : GenericState
    data class Loading(val url: String) : GenericState
    data class Error(val url: String, val message: String) : GenericState
    data class Video(val url: String, val info: YtDlpInfo) : GenericState
    data class Playlist(val url: String, val info: YtDlpInfo) : GenericState
}

/** 通用解析的界面状态持有者（跨 Tab 保留结果），自动附带已导入的网站 Cookie。 */
class YtDlpController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var state by mutableStateOf<GenericState>(GenericState.Idle)
        private set

    var lastUrl by mutableStateOf("")
        private set

    fun resolve(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage(trimmed)?.let { msg ->
            state = GenericState.Error(trimmed, msg)
            return
        }
        lastUrl = trimmed
        state = GenericState.Loading(trimmed)
        val cookie = CookieStore.header(appContext)
        val cookieFile = CookieStore.activeCookieFilePath(appContext)
        scope.launch {
            val result = YtDlpEngine.extract(appContext, trimmed, cookie = cookie, cookieFile = cookieFile)
            state = result.fold(
                onSuccess = { info ->
                    if (info.kind == "playlist" && info.entries.isNotEmpty()) {
                        GenericState.Playlist(trimmed, info)
                    } else {
                        GenericState.Video(trimmed, info)
                    }
                },
                onFailure = { error ->
                    GenericState.Error(trimmed, error.message ?: "解析失败，请检查链接或稍后再试")
                },
            )
        }
    }

    fun retry() {
        if (lastUrl.isNotBlank()) resolve(lastUrl)
    }

    fun reset() {
        state = GenericState.Idle
    }
}
