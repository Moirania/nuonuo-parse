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
}
