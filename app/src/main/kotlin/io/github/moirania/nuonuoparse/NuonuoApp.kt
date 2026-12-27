/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import android.app.Application
import com.yunx.app.util.AppStrings
import com.yunx.app.util.StorageDirs
import io.github.moirania.nuonuoparse.ui.login.AccountLoginManager

class NuonuoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppStrings.install(this)
        AccountLoginManager.init(this)
        runCatching { StorageDirs.ensureDefaultDir() }
    }
}
