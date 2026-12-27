/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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
    SharePlatform.CNB -> EngineR.drawable.logo_cnb
    SharePlatform.GITEE -> EngineR.drawable.logo_gitee
    SharePlatform.CTFILE -> EngineR.drawable.logo_ctfile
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
fun historyLogo(sourceType: String, platform: String): Int? = when {
    platform == SharePlatform.GITEE.name -> EngineR.drawable.logo_gitee
    platform == SharePlatform.CTFILE.name -> EngineR.drawable.logo_ctfile
    platform == SharePlatform.CNB.name -> EngineR.drawable.logo_cnb
    sourceType == "DRIVE" -> SharePlatform.entries.firstOrNull { it.name == platform }?.let(::sharePlatformLogo)
    sourceType == "VIDEO" -> VideoPlatform.entries.firstOrNull { it.name == platform }?.let(::videoPlatformLogo)
    sourceType == "GITHUB" -> EngineR.drawable.logo_github
    else -> null
}

fun historyPlatformLabel(sourceType: String, platform: String): String = when {
    platform == SharePlatform.GITEE.name -> SharePlatform.GITEE.displayName
    platform == SharePlatform.CTFILE.name -> SharePlatform.CTFILE.displayName
    platform == SharePlatform.CNB.name -> SharePlatform.CNB.displayName
    sourceType == "DRIVE" -> SharePlatform.entries.firstOrNull { it.name == platform }?.displayName ?: platform
    sourceType == "VIDEO" -> VideoPlatform.entries.firstOrNull { it.name == platform }?.displayName ?: platform
    sourceType == "GITHUB" -> SharePlatform.GITHUB.displayName
    else -> platform
}

/** GitHub / X 纯黑剪影图标在深色卡片上自动反白（保留透明通道，不会糊成白块），浅色背景保持原样。 */
@Composable
fun platformLogoColorFilter(logoRes: Int): androidx.compose.ui.graphics.ColorFilter? {
    val bg = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background
    val isDarkSurface = bg.luminance() < 0.5f
    val isBlackGlyph = logoRes == EngineR.drawable.logo_github || logoRes == EngineR.drawable.logo_x
    return if (isBlackGlyph && isDarkSurface) {
        androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.White)
    } else {
        null
    }
}

/** yt-dlp 通用解析结果里的站点名 → 官方品牌图标；未收录站点返回 null。 */
@DrawableRes
fun ytDlpSiteLogo(site: String): Int? {
    val s = site.trim().lowercase(Locale.ROOT)
    return when {
        s.contains("youtube") || s == "yt" -> EngineR.drawable.logo_youtube
        s == "x" || s.contains("twitter") || s.startsWith("x ") -> EngineR.drawable.logo_x
        s.contains("tiktok") -> EngineR.drawable.logo_tiktok
        s.contains("instagram") -> EngineR.drawable.logo_instagram
        else -> null
    }
}

/**
 * 明确未集成的链接类型提前给出清晰中文说明，避免丢给 yt-dlp 后只报一串难懂的底层错误。
 * 返回 null 表示不是这几类受限链接，可以继续正常解析。
 */
fun unsupportedLinkMessage(raw: String): String? {
    val t = raw.trim()
    val lower = t.lowercase(Locale.ROOT)
    if (lower.startsWith("magnet:") || "magnet:?xt=" in lower || lower.startsWith("thunder://") || lower.startsWith("ed2k://")) {
        return "暂不支持磁力链接、种子或迅雷/电驴协议下载（本地 BT 引擎属于桌面级功能，没有集成进手机包）"
    }
    if (lower.startsWith("tg://") || Regex("""https?://(?:www\.)?(?:t\.me|telegram\.me|telegram\.org|tx\.me)/[^\s]*""", RegexOption.IGNORE_CASE).containsMatchIn(t)) {
        return "暂不支持 Telegram 链接解析（Telegram 与 MTProto 客户端属于桌面级功能，没有集成进手机包）"
    }
    return null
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


/**
 * 统一的矢量图标按钮（非 Emoji）：固定正方形外框、图标严格居中、可选圆角浅底，杜绝不同符号字形错位。
 * contentDescription 必填，方便读屏与自动化测试识别。
 */
@Composable
fun ActionIconButton(
    symbol: VariableSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    tint: androidx.compose.ui.graphics.Color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
    background: androidx.compose.ui.graphics.Color? = null,
    enabled: Boolean = true,
) {
    val vec = rememberSymbolIcon(symbol)
    ActionIconButtonContent(
        icon = { mod, desc, color ->
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = vec,
                contentDescription = desc,
                modifier = mod,
                tint = color,
            )
        },
        iconSize = iconSize,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = size,
        tint = tint,
        background = background,
        enabled = enabled,
    )
}

/** 使用自定义 VectorDrawable（如二维码矢量图标）的图标按钮，与符号版保持同一尺寸与居中规则。 */
@Composable
fun ActionIconButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    tint: androidx.compose.ui.graphics.Color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
    background: androidx.compose.ui.graphics.Color? = null,
    enabled: Boolean = true,
) {
    val painter = androidx.compose.ui.res.painterResource(iconRes)
    ActionIconButtonContent(
        icon = { mod, desc, color ->
            androidx.compose.foundation.Image(
                painter = painter,
                contentDescription = desc,
                modifier = mod,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(color),
            )
        },
        iconSize = iconSize,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = size,
        tint = tint,
        background = background,
        enabled = enabled,
    )
}

@Composable
private fun ActionIconButtonContent(
    icon: @Composable (Modifier, String, androidx.compose.ui.graphics.Color) -> Unit,
    iconSize: androidx.compose.ui.unit.Dp,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    size: androidx.compose.ui.unit.Dp,
    tint: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color?,
    enabled: Boolean,
) {
    val bg = background
    top.yukonga.miuix.kmp.basic.IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size)
            .then(
                if (bg != null) Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(size / 3))
                    .background(bg) else Modifier
            ),
        minWidth = size,
        minHeight = size,
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            icon(
                Modifier.size(iconSize),
                contentDescription,
                if (enabled) tint else top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}
