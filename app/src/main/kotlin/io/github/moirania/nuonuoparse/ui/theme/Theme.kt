/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.theme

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
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** 全局字体：Sarasa Mono SC Regular。 */
val SarasaMono: FontFamily = FontFamily(Font(R.font.sarasa_mono_sc, FontWeight.Normal))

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

private fun TextStyle.withAppFont(): TextStyle = copy(fontFamily = SarasaMono)

private fun appTextStyles(): TextStyles {
    val base = defaultTextStyles()
    return TextStyles(
        main = base.main.withAppFont(),
        paragraph = base.paragraph.withAppFont(),
        body1 = base.body1.withAppFont(),
        body2 = base.body2.withAppFont(),
        button = base.button.withAppFont(),
        footnote1 = base.footnote1.withAppFont(),
        footnote2 = base.footnote2.withAppFont(),
        headline1 = base.headline1.withAppFont(),
        headline2 = base.headline2.withAppFont(),
        subtitle = base.subtitle.withAppFont(),
        title1 = base.title1.withAppFont(),
        title2 = base.title2.withAppFont(),
        title3 = base.title3.withAppFont(),
        title4 = base.title4.withAppFont(),
    )
}

/**
 * 应用主题。
 *
 * @param darkMode 0 = 跟随系统，1 = 浅色，2 = 深色
 */
@Composable
fun NuonuoTheme(
    darkMode: Int,
    content: @Composable () -> Unit,
) {
    val mode = when (darkMode) {
        1 -> ColorSchemeMode.Light
        2 -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }
    val controller = remember(mode) {
        ThemeController(
            colorSchemeMode = mode,
            lightColors = BananaLight,
            darkColors = BananaDark,
        )
    }
    val textStyles = remember { appTextStyles() }
    MiuixTheme(controller = controller, textStyles = textStyles, content = content)
}
