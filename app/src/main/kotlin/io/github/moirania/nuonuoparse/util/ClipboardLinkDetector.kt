/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.ClipboardManager
import android.content.Context
import com.yunx.app.data.network.ShareLinkParser
import com.yunx.app.data.network.video.VideoLinkParser

/** 从剪贴板文本里识别出的链接。 */
data class ClipboardLink(
    val url: String,
    val rawText: String,
    val platformLabel: String,
)

object ClipboardLinkDetector {

    // 链接遇到空白、中文或全角标点就截断，避免把后面的中文文案吞进 URL
    private val urlRegex = Regex(
        """(https?://[^\s\u3000-\u303f\u4e00-\u9fff\uff00-\uffef]+|magnet:\?[^\s\u3000-\u303f\u4e00-\u9fff\uff00-\uffef]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val trailing = charArrayOf('。', '，', ',', '；', ';', ')', ']', '}', '"', '\'', '、', '！', '？', '…', '.', '!', '?')

    /** 从任意文本里提取第一条链接，并尽量识别所属平台。 */
    fun extract(text: String): ClipboardLink? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val match = urlRegex.find(trimmed) ?: return null
        val url = match.value.trimEnd(*trailing)
        if (url.isBlank()) return null
        return ClipboardLink(
            url = url,
            rawText = trimmed,
            platformLabel = detectPlatformLabel(trimmed, url),
        )
    }

    private fun detectPlatformLabel(text: String, url: String): String {
        if (url.startsWith("magnet:", ignoreCase = true)) return "磁力链接"
        runCatching { ShareLinkParser.parse(text) }.getOrNull()?.let { parsed ->
            return parsed.platform.displayName
        }
        runCatching { VideoLinkParser.parse(text) }.getOrNull()?.let { detected ->
            return detected.platform.displayName
        }
        val host = url.substringAfter("://").substringBefore('/').lowercase()
        return when {
            host == "github.com" || host.endsWith(".github.com") || host == "githubusercontent.com" -> "GitHub"
            host == "cnb.cool" || host.endsWith(".cnb.cool") -> "CNB"
            host == "gitee.com" || host.endsWith(".gitee.com") || host.endsWith("giteeusercontent.com") -> "Gitee"
            host == "ctfile.com" || host.endsWith(".ctfile.com") || host.contains("ctfile") -> "城通网盘"
            host.endsWith("youtube.com") || host == "youtu.be" -> "YouTube"
            host.endsWith("x.com") || host.endsWith("twitter.com") -> "X"
            host.endsWith("tiktok.com") -> "TikTok"
            host.endsWith("instagram.com") -> "Instagram"
            host.endsWith("bilibili.com") || host == "b23.tv" -> "哔哩哔哩"
            host.endsWith("douyin.com") || host == "v.douyin.com" -> "抖音"
            host.endsWith("xiaohongshu.com") || host == "xhslink.com" -> "小红书"
            host.endsWith("telegram.org") || host == "t.me" -> "Telegram"
            else -> host.removePrefix("www.")
        }
    }

    /** 读取系统剪贴板并识别链接；没有权限或剪贴板为空时返回 null。 */
    fun readFromClipboard(context: Context): ClipboardLink? {
        return runCatching {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return null
            val clip = manager.primaryClip ?: return null
            if (clip.itemCount <= 0) return null
            val text = clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
            extract(text)
        }.getOrNull()
    }
}
