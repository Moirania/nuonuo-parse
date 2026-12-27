/*
 * 糯糯解析 - 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.util

import android.content.Context
import androidx.annotation.StringRes

/** 引擎层取字符串的统一入口；由 Application.onCreate 调用 [install] 装配。 */
object AppStrings {
    @Volatile
    private var ctx: Context? = null

    fun install(context: Context) {
        ctx = context.applicationContext
    }

    fun get(@StringRes resId: Int, vararg args: Any): String {
        val base = ctx ?: return ""
        return runCatching {
            if (args.isEmpty()) base.getString(resId) else base.getString(resId, *args)
        }.getOrDefault("")
    }
}
