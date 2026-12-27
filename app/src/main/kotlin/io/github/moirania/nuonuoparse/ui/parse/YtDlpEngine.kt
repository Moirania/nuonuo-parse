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
    val httpHeaders: Map<String, String>,
)

data class YtDlpEntry(
    val title: String,
    val url: String,
    val uploader: String,
    val duration: Int,
)

data class YtDlpInfo(
    val kind: String,
    val title: String,
    val site: String,
    val uploader: String,
    val duration: Int,
    val thumbnail: String,
    val webpageUrl: String,
    val formats: List<YtDlpFormat>,
    val entries: List<YtDlpEntry>,
)

/** 通用解析（yt-dlp）引擎：通过 Chaquopy 调用应用内置的 Python 与 yt-dlp。 */
object YtDlpEngine {

    @Volatile
    private var started = false

    @Volatile
    private var broken = false

    @Synchronized
    private fun ensureStarted(context: Context) {
        if (started) return
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(context.applicationContext))
        }
        started = true
    }

    /** 是否可用（在 IO 线程调用；首次会启动 Python，耗时稍长）。 */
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

    suspend fun extract(context: Context, url: String, cookie: String = ""): Result<YtDlpInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureStarted(context)
                val module = Python.getInstance().getModule("nuonuo_ytdlp")
                val raw = module.callAttr("extract", url, cookie).toString()
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("error").ifBlank { "解析失败，请检查链接" })
                }
                parseInfo(json)
            }
        }

    private fun parseInfo(json: JSONObject): YtDlpInfo {
        val formats = mutableListOf<YtDlpFormat>()
        val formatArray = json.optJSONArray("formats") ?: JSONArray()
        for (i in 0 until formatArray.length()) {
            val item = formatArray.optJSONObject(i) ?: continue
            val headersObj = item.optJSONObject("httpHeaders")
            val headers = buildMap {
                if (headersObj != null) {
                    val keys = headersObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = headersObj.optString(key)
                        if (value.isNotEmpty()) put(key, value)
                    }
                }
            }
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
        return YtDlpInfo(
            kind = json.optString("kind"),
            title = json.optString("title"),
            site = json.optString("site"),
            uploader = json.optString("uploader"),
            duration = json.optInt("duration"),
            thumbnail = json.optString("thumbnail"),
            webpageUrl = json.optString("webpageUrl"),
            formats = formats,
            entries = entries,
        )
    }
}

sealed interface GenericState {
    data object Idle : GenericState
    data class Loading(val url: String) : GenericState
    data class Error(val url: String, val message: String) : GenericState
    data class Video(val url: String, val info: YtDlpInfo) : GenericState
    data class Playlist(val url: String, val info: YtDlpInfo) : GenericState
}

/** 通用解析的界面状态持有者（跨 Tab 保留结果）。 */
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
        lastUrl = trimmed
        state = GenericState.Loading(trimmed)
        scope.launch {
            val result = YtDlpEngine.extract(appContext, trimmed)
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
