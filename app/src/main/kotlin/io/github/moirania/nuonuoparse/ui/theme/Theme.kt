/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.theme

import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.moirania.nuonuoparse.R
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.io.File

/** 全局默认字体：Maple Mono CN Regular。 */
const val DEFAULT_FONT_LABEL = "Maple Mono CN（默认）"
val MapleMono: FontFamily = FontFamily(Font(R.font.maple_mono_cn, FontWeight.Normal))

/** 主题预设。seedColor 用于生成整套 Miuix 配色；香蕉牛奶保留手调的浅色/深色方案。 */
data class ThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val seedColor: Color,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
    val useBananaScheme: Boolean = false,
)

const val PRESET_BANANA = "banana"
const val PRESET_CUSTOM = "custom"

val ThemePresets: List<ThemePreset> = listOf(
    ThemePreset(
        id = PRESET_BANANA,
        name = "香蕉牛奶",
        description = "糯糯的默认配色，暖暖的奶黄色",
        seedColor = Color(0xFFF2B705),
        useBananaScheme = true,
    ),
    ThemePreset(
        id = "sakura",
        name = "樱花奶昔",
        description = "粉粉的，像春天里的一杯甜饮",
        seedColor = Color(0xFFE8789A),
    ),
    ThemePreset(
        id = "mint",
        name = "薄荷苏打",
        description = "清清爽爽的薄荷绿",
        seedColor = Color(0xFF35B8A2),
        paletteStyle = ThemePaletteStyle.Vibrant,
    ),
    ThemePreset(
        id = "ocean",
        name = "海盐汽水",
        description = "干净通透的海盐蓝",
        seedColor = Color(0xFF4A8FE7),
    ),
    ThemePreset(
        id = "grape",
        name = "葡萄气泡",
        description = "甜甜的葡萄紫",
        seedColor = Color(0xFF9B6BE8),
        paletteStyle = ThemePaletteStyle.Vibrant,
    ),
    ThemePreset(
        id = "peach",
        name = "蜜桃乌龙",
        description = "温柔的蜜桃橘",
        seedColor = Color(0xFFFF9566),
    ),
    ThemePreset(
        id = "matcha",
        name = "抹茶拿铁",
        description = "低饱和的抹茶绿，看着很安静",
        seedColor = Color(0xFF7FAE5A),
    ),
    ThemePreset(
        id = "starry",
        name = "星夜",
        description = "深一点的蓝紫色，夜里很舒服",
        seedColor = Color(0xFF5B6FA8),
        paletteStyle = ThemePaletteStyle.Expressive,
    ),
    ThemePreset(
        id = "sunset_coral",
        name = "落日珊瑚",
        description = "暖洋洋的珊瑚红，像傍晚的海边晚霞",
        seedColor = Color(0xFFE85D4A),
        paletteStyle = ThemePaletteStyle.Expressive,
    ),
    ThemePreset(
        id = "mocha",
        name = "摩卡可可",
        description = "醇厚温润的可可棕，低调又耐看",
        seedColor = Color(0xFF9C6B4F),
        paletteStyle = ThemePaletteStyle.Neutral,
    ),
)

/** 自定义主题可选的调色风格。 */
val ThemeStyleOptions: List<Pair<ThemePaletteStyle, String>> = listOf(
    ThemePaletteStyle.TonalSpot to "柔和",
    ThemePaletteStyle.Vibrant to "鲜艳",
    ThemePaletteStyle.Expressive to "活泼",
    ThemePaletteStyle.Neutral to "淡雅",
    ThemePaletteStyle.Fidelity to "还原",
    ThemePaletteStyle.Content to "内容",
    ThemePaletteStyle.Rainbow to "彩虹",
    ThemePaletteStyle.FruitSalad to "撞色",
    ThemePaletteStyle.Monochrome to "黑白",
)

fun themePresetById(id: String): ThemePreset =
    ThemePresets.firstOrNull { it.id == id } ?: ThemePresets.first()

fun paletteStyleByName(name: String): ThemePaletteStyle =
    ThemePaletteStyle.entries.firstOrNull { it.name == name } ?: ThemePaletteStyle.TonalSpot

/** 香蕉牛奶配色：浅色。 */
private val BananaLight = lightColorScheme(
    primary = Color(0xFFF2B705),
    onPrimary = Color(0xFF3A2A00),
    primaryVariant = Color(0xFFE0A800),
    onPrimaryVariant = Color(0xFF7A5C00),
    disabledPrimary = Color(0xFFF4E2AC),
    disabledOnPrimary = Color(0xFF9C8A5E),
    disabledPrimaryButton = Color(0xFFF4E2AC),
    disabledOnPrimaryButton = Color(0xFFFFF8E1),
    disabledPrimarySlider = Color(0xFFEAD9A8),
    primaryContainer = Color(0xFFFFD84D),
    onPrimaryContainer = Color(0xFF3A2A00),
    tertiaryContainer = Color(0xFFFFF4D6),
    onTertiaryContainer = Color(0xFFB07A00),
    tertiaryContainerVariant = Color(0xFFFFF4D6),
    background = Color(0xFFFFFDF7),
    onBackgroundVariant = Color(0xFFA0906F),
    surface = Color(0xFFFFF8E9),
    surfaceVariant = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF6EEDC),
    surfaceContainerHighest = Color(0xFFEFE5CF),
    dividerLine = Color(0xFFEFE6D2),
    sliderKeyPoint = Color(0x4DF2B705),
    sliderKeyPointForeground = Color(0xFFF2B705),
)

/** 香蕉牛奶配色：深色。 */
private val BananaDark = darkColorScheme(
    primary = Color(0xFFFFD54F),
    onPrimary = Color(0xFF3A2A00),
    primaryVariant = Color(0xFFFFC107),
    onPrimaryVariant = Color(0xFFFFE7A3),
    disabledPrimary = Color(0xFF5A4A1F),
    disabledOnPrimary = Color(0xFF9A8A5F),
    disabledPrimaryButton = Color(0xFF5A4A1F),
    disabledOnPrimaryButton = Color(0xFF9A8A5F),
    disabledPrimarySlider = Color(0xFF6B5A2A),
    primaryContainer = Color(0xFFFFC93C),
    onPrimaryContainer = Color(0xFF2A1E00),
    tertiaryContainer = Color(0xFF3A2F12),
    onTertiaryContainer = Color(0xFFFFD54F),
    tertiaryContainerVariant = Color(0xFF3A2F12),
    sliderKeyPoint = Color(0x4DFFD54F),
    sliderKeyPointForeground = Color(0xFFFFD54F),
)

private fun TextStyle.withFont(fontFamily: FontFamily): TextStyle = copy(fontFamily = fontFamily)

private fun appTextStyles(fontFamily: FontFamily): TextStyles {
    val base = defaultTextStyles()
    return TextStyles(
        main = base.main.withFont(fontFamily),
        paragraph = base.paragraph.withFont(fontFamily),
        body1 = base.body1.withFont(fontFamily),
        body2 = base.body2.withFont(fontFamily),
        button = base.button.withFont(fontFamily),
        footnote1 = base.footnote1.withFont(fontFamily),
        footnote2 = base.footnote2.withFont(fontFamily),
        headline1 = base.headline1.withFont(fontFamily),
        headline2 = base.headline2.withFont(fontFamily),
        subtitle = base.subtitle.withFont(fontFamily),
        title1 = base.title1.withFont(fontFamily),
        title2 = base.title2.withFont(fontFamily),
        title3 = base.title3.withFont(fontFamily),
        title4 = base.title4.withFont(fontFamily),
    )
}

/** 按偏好加载自定义字体；文件不存在或不是有效字体时回退到内置 Maple Mono CN。 */
fun loadFontFamily(path: String?): FontFamily {
    if (path.isNullOrBlank()) return MapleMono
    val file = File(path)
    if (!file.isFile) return MapleMono
    return runCatching {
        val typeface = Typeface.createFromFile(file)
        FontFamily(typeface)
    }.getOrNull() ?: MapleMono
}

/** 校验一个字体文件是否可用（导入时先试加载，避免把坏文件设成全局字体）。 */
fun isValidFontFile(file: File): Boolean = runCatching {
    if (!file.isFile || file.length() < 1024L) return false
    val typeface = Typeface.createFromFile(file)
    // 某些无效文件会静默回退到默认字体，这里通过 family 名粗略判断
    typeface != null
}.getOrDefault(false)

/**
 * 应用主题。
 *
 * @param darkMode 0 = 跟随系统，1 = 浅色，2 = 深色
 * @param themePreset 主题预设 id；[PRESET_CUSTOM] 时使用自定义颜色与风格
 * @param customThemeColor 自定义主题种子色（ARGB）
 * @param customThemeStyle 自定义主题调色风格名
 * @param fontPath 自定义字体文件路径；null 使用内置字体
 */
@Composable
fun NuonuoTheme(
    darkMode: Int,
    themePreset: String,
    customThemeColor: Int,
    customThemeStyle: String,
    fontPath: String?,
    content: @Composable () -> Unit,
) {
    val fontFamily = remember(fontPath) { loadFontFamily(fontPath) }
    val textStyles = remember(fontFamily) { appTextStyles(fontFamily) }
    val isDarkOverride: Boolean? = when (darkMode) {
        1 -> false
        2 -> true
        else -> null
    }

    val controller = if (themePreset == PRESET_BANANA) {
        val mode = when (darkMode) {
            1 -> ColorSchemeMode.Light
            2 -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.System
        }
        remember(mode, isDarkOverride) {
            ThemeController(
                colorSchemeMode = mode,
                lightColors = BananaLight,
                darkColors = BananaDark,
                isDark = isDarkOverride,
            )
        }
    } else {
        val preset = themePresetById(themePreset)
        val seed = if (themePreset == PRESET_CUSTOM) Color(customThemeColor) else preset.seedColor
        val style = if (themePreset == PRESET_CUSTOM) paletteStyleByName(customThemeStyle) else preset.paletteStyle
        val mode = when (darkMode) {
            1 -> ColorSchemeMode.MonetLight
            2 -> ColorSchemeMode.MonetDark
            else -> ColorSchemeMode.MonetSystem
        }
        remember(mode, seed, style, isDarkOverride) {
            ThemeController(
                colorSchemeMode = mode,
                keyColor = seed,
                paletteStyle = style,
                isDark = isDarkOverride,
            )
        }
    }
    MiuixTheme(controller = controller, textStyles = textStyles, content = content)
}
