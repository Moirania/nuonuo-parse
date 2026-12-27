/*
 * 糯糯解析 - 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.util

import android.webkit.WebSettings
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/** 让 WebView 的 client hints 与自定义 UA 保持一致，避免登录页风控识别为矛盾指纹。 */
internal fun WebSettings.alignClientHintsWith(userAgent: String) {
    if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
    val major = Regex("Chrome/(\\d+)").find(userAgent)?.groupValues?.get(1) ?: "131"
    val full = "$major.0.0.0"
    val brandVersions = listOf(
        Triple("Google Chrome", major, full),
        Triple("Chromium", major, full),
        Triple("Not_A Brand", "24", "24.0.0.0")
    ).map { (brand, brandMajor, brandFull) ->
        UserAgentMetadata.BrandVersion.Builder()
            .setBrand(brand)
            .setMajorVersion(brandMajor)
            .setFullVersion(brandFull)
            .build()
    }
    val isAndroid = userAgent.contains("Android")
    val isIos = userAgent.contains("iPhone") || userAgent.contains("iPad")
    val metadata = UserAgentMetadata.Builder()
        .setBrandVersionList(brandVersions)
        .setFullVersion(full)
        .setPlatform(if (isAndroid) "Android" else if (isIos) "iOS" else "Windows")
        .setPlatformVersion(if (isAndroid) "14.0.0" else if (isIos) "17.0.0" else "10.0.0")
        .setArchitecture(if (isAndroid || isIos) "" else "x86")
        .setModel(if (isAndroid) "Pixel 8" else "")
        .setMobile(isAndroid || isIos || userAgent.contains("Mobile"))
        .setWow64(false)
        .build()
    WebSettingsCompat.setUserAgentMetadata(this, metadata)
}
