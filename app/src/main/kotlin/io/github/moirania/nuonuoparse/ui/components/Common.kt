/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import com.yunx.app.data.network.SharePlatform
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.R as EngineR
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import java.util.Locale

/** Miuix 符号图标 → ImageVector（按图标缓存，避免每次重组都重新构建路径）。 */
@Composable
fun rememberSymbolIcon(symbol: VariableSymbol): ImageVector =
    remember(symbol) { symbol.toImageVector() }

@DrawableRes
fun sharePlatformLogo(platform: SharePlatform): Int = when (platform) {
    SharePlatform.QUARK -> EngineR.drawable.logo_quark
    SharePlatform.UC -> EngineR.drawable.logo_uc
    SharePlatform.XUNLEI -> EngineR.drawable.logo_xunlei
    SharePlatform.BAIDU -> EngineR.drawable.logo_baidu
    SharePlatform.C139 -> EngineR.drawable.logo_c139
    SharePlatform.PAN123 -> EngineR.drawable.logo_123pan
    SharePlatform.PAN115 -> EngineR.drawable.logo_pan115
    SharePlatform.GUANGYA -> EngineR.drawable.logo_guangya
    SharePlatform.ILANZOU -> EngineR.drawable.logo_ilanzou
    SharePlatform.LANZOU -> EngineR.drawable.logo_lanzou
    SharePlatform.GITHUB -> EngineR.drawable.logo_github
}

@DrawableRes
fun videoPlatformLogo(platform: VideoPlatform): Int = when (platform) {
    VideoPlatform.DOUYIN -> EngineR.drawable.logo_douyin
    VideoPlatform.XHS -> EngineR.drawable.logo_xhs
    VideoPlatform.KUAISHOU -> EngineR.drawable.logo_kuaishou
    VideoPlatform.WEIBO -> EngineR.drawable.logo_weibo
    VideoPlatform.ACFUN -> EngineR.drawable.logo_acfun
    VideoPlatform.BILIBILI -> EngineR.drawable.logo_bilibili
    VideoPlatform.PIXIV -> EngineR.drawable.logo_pixiv
    VideoPlatform.WECHAT_MP -> EngineR.drawable.logo_wechat_mp
}

/** 解析历史里的平台标识（枚举 name）→ 图标；查不到返回 null。 */
@DrawableRes
fun historyLogo(sourceType: String, platform: String): Int? = when (sourceType) {
    "DRIVE" -> SharePlatform.entries.firstOrNull { it.name == platform }?.let(::sharePlatformLogo)
    "VIDEO" -> VideoPlatform.entries.firstOrNull { it.name == platform }?.let(::videoPlatformLogo)
    "GITHUB" -> EngineR.drawable.logo_github
    else -> null
}

fun historyPlatformLabel(sourceType: String, platform: String): String = when (sourceType) {
    "DRIVE" -> SharePlatform.entries.firstOrNull { it.name == platform }?.displayName ?: platform
    "VIDEO" -> VideoPlatform.entries.firstOrNull { it.name == platform }?.displayName ?: platform
    "GITHUB" -> SharePlatform.GITHUB.displayName
    else -> platform
}

/** 字节数 → 人类可读大小（负数视为未知）。 */
fun formatSize(bytes: Long): String {
    if (bytes < 0) return "未知大小"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return if (value >= 100.0) {
        String.format(Locale.US, "%.0f %s", value, units[index])
    } else {
        String.format(Locale.US, "%.1f %s", value, units[index])
    }
}

/** 速度（字节/秒）→ "1.2 MB/s"；0 或负数显示 "--"。 */
fun formatSpeed(bytesPerSecond: Long): String =
    if (bytesPerSecond <= 0L) "--" else "${formatSize(bytesPerSecond)}/s"

/** 毫秒 → "01:23" 或 "1:02:03"；负数返回空串。 */
fun formatDuration(millis: Long): String {
    if (millis < 0) return ""
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** 时间戳（毫秒）→ "刚刚 / 12 分钟前 / 3 小时前 / 2 天前 / 2026-12-27" */
fun formatRelativeTime(timestampMillis: Long, now: Long = System.currentTimeMillis()): String {
    val diff = now - timestampMillis
    return when {
        diff < 60_000L -> "刚刚"
        diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
        diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
        else -> java.text.SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(java.util.Date(timestampMillis))
    }
}
