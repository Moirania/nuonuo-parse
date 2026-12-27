/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import kotlinx.coroutines.flow.MutableStateFlow

enum class AppTab(val label: String) {
    PARSE("解析"),
    DOWNLOADS("下载"),
    SETTINGS("设置"),
}

/** 跨 Activity / 通知 / 分享入口的一次性事件。 */
object AppEvents {
    val openTab = MutableStateFlow<AppTab?>(null)
    val sharedText = MutableStateFlow<String?>(null)
}
