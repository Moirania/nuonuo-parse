/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import android.content.Context

/** 界面层自己的轻量偏好（引擎下载/解析偏好仍由 YunX 的 SettingsRepository 管理）。 */
class AppPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("nuonuo_prefs", Context.MODE_PRIVATE)

    /** 0 = 跟随系统，1 = 浅色，2 = 深色 */
    var darkMode: Int
        get() = prefs.getInt("dark_mode", 0).coerceIn(0, 2)
        set(value) = prefs.edit().putInt("dark_mode", value.coerceIn(0, 2)).apply()

    /** 是否已经看过「开源免费 · 禁止倒卖」提示 */
    var antiResaleAccepted: Boolean
        get() = prefs.getBoolean("anti_resale_accepted", false)
        set(value) = prefs.edit().putBoolean("anti_resale_accepted", value).apply()

    /** 主题预设 id（banana / sakura / mint / ocean / grape / peach / matcha / custom） */
    var themePreset: String
        get() = prefs.getString("theme_preset", "banana") ?: "banana"
        set(value) = prefs.edit().putString("theme_preset", value).apply()

    /** 自定义主题的种子色（ARGB） */
    var customThemeColor: Int
        get() = prefs.getInt("custom_theme_color", 0xFFF2B705.toInt())
        set(value) = prefs.edit().putInt("custom_theme_color", value).apply()

    /** 自定义主题的调色风格（TonalSpot / Vibrant / Expressive / Neutral ...） */
    var customThemeStyle: String
        get() = prefs.getString("custom_theme_style", "TonalSpot") ?: "TonalSpot"
        set(value) = prefs.edit().putString("custom_theme_style", value).apply()

    /** 导入的主题图片路径（已复制到应用私有目录） */
    var themeImagePath: String?
        get() = prefs.getString("theme_image_path", null)
        set(value) = prefs.edit().putString("theme_image_path", value).apply()

    /** 自定义字体文件路径（已复制到应用私有目录）；null 表示使用内置字体 */
    var customFontPath: String?
        get() = prefs.getString("custom_font_path", null)
        set(value) = prefs.edit().putString("custom_font_path", value).apply()

    /** 自定义字体显示名（原文件名） */
    var customFontName: String?
        get() = prefs.getString("custom_font_name", null)
        set(value) = prefs.edit().putString("custom_font_name", value).apply()

    /** 最近一次忽略掉的剪贴板链接（避免反复提示同一条） */
    var dismissedClipboardLink: String?
        get() = prefs.getString("dismissed_clipboard_link", null)
        set(value) = prefs.edit().putString("dismissed_clipboard_link", value).apply()

    /** 通用解析清晰度上限偏好：0 = 自动最高，其余为 1080 / 720 / 480 / 360 */
    var preferredMaxHeight: Int
        get() = prefs.getInt("preferred_max_height", 0)
        set(value) = prefs.edit().putInt("preferred_max_height", value).apply()

    /** 通用解析优先 H.264（mp4/avc1），兼容合轨与更多设备播放器 */
    var preferH264: Boolean
        get() = prefs.getBoolean("prefer_h264", true)
        set(value) = prefs.edit().putBoolean("prefer_h264", value).apply()
}
