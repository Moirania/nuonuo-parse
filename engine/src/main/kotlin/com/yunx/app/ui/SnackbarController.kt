/*
 * 糯糯解析 - 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 引擎层提示消息总线；界面层订阅 [events] 并用 Miuix Snackbar 展示。 */
object SnackbarController {
    private var sequence = 0L
    private val _events = MutableStateFlow<Pair<Long, String>?>(null)
    val events: StateFlow<Pair<Long, String>?> = _events.asStateFlow()

    @Synchronized
    fun show(message: String) {
        if (message.isBlank()) return
        _events.value = (++sequence) to message
    }
}
