/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import com.yunx.app.R as EngineR
import com.yunx.app.data.download.DownloadPlatform
import com.yunx.app.data.network.SharePlatform
import com.yunx.app.data.network.PlatformTokenStore
import com.yunx.app.data.network.video.VideoPlatform

/**
 * 登录目标。登录界面本身直接使用 YunX 原项目的源码（位于 engine 模块 com.yunx.app.ui.login），
 * 这里只负责入口定位与状态查询。
 */
sealed interface LoginTarget {
    val openManageFirst: Boolean

    data class Netdisk(
        val platform: String,
        override val openManageFirst: Boolean = false,
    ) : LoginTarget

    data class Video(
        val platform: VideoPlatform,
        override val openManageFirst: Boolean = false,
    ) : LoginTarget

    data class Token(
        val platformKey: String,
        override val openManageFirst: Boolean = false,
    ) : LoginTarget
}

data class TokenLoginItem(
    val key: String,
    val label: String,
    val logoRes: Int,
)

/** 使用访问令牌 / 会话 Token 登录的平台（与网盘 Cookie/扫码登录分开）。 */
val TokenLoginItems = listOf(
    TokenLoginItem(PlatformTokenStore.PLATFORM_GITHUB, "GitHub", EngineR.drawable.logo_github),
    TokenLoginItem(PlatformTokenStore.PLATFORM_CNB, "CNB（cnb.cool）", EngineR.drawable.logo_cnb),
    TokenLoginItem(PlatformTokenStore.PLATFORM_GITEE, "Gitee", EngineR.drawable.logo_gitee),
    TokenLoginItem(PlatformTokenStore.PLATFORM_CTFILE, "城通网盘", EngineR.drawable.logo_ctfile),
)

data class NetdiskLoginItem(
    val key: String,
    val label: String,
    val logoRes: Int,
)

val NetdiskLoginItems = listOf(
    NetdiskLoginItem(DownloadPlatform.QUARK, "夸克网盘", EngineR.drawable.logo_quark),
    NetdiskLoginItem(DownloadPlatform.UC, "UC 网盘", EngineR.drawable.logo_uc),
    NetdiskLoginItem(DownloadPlatform.XUNLEI, "迅雷网盘", EngineR.drawable.logo_xunlei),
    NetdiskLoginItem(DownloadPlatform.BAIDU, "百度网盘", EngineR.drawable.logo_baidu),
    NetdiskLoginItem(DownloadPlatform.C139, "139 云盘", EngineR.drawable.logo_c139),
    NetdiskLoginItem(DownloadPlatform.PAN123, "123 云盘", EngineR.drawable.logo_123pan),
    NetdiskLoginItem(DownloadPlatform.PAN115, "115 网盘", EngineR.drawable.logo_pan115),
    NetdiskLoginItem(DownloadPlatform.GUANGYA, "光鸭云盘", EngineR.drawable.logo_guangya),
    NetdiskLoginItem(DownloadPlatform.ILANZOU, "蓝奏云优享版", EngineR.drawable.logo_ilanzou),
    NetdiskLoginItem(DownloadPlatform.LANZOU, "蓝奏云", EngineR.drawable.logo_lanzou),
)

fun netdiskLoginLabel(platform: String): String =
    NetdiskLoginItems.firstOrNull { it.key == platform }?.label ?: platform

fun netdiskLoginLogo(platform: String): Int =
    NetdiskLoginItems.firstOrNull { it.key == platform }?.logoRes ?: EngineR.drawable.logo_quark

fun SharePlatform.toNetdiskLoginKey(): String? = when (this) {
    SharePlatform.QUARK -> DownloadPlatform.QUARK
    SharePlatform.UC -> DownloadPlatform.UC
    SharePlatform.XUNLEI -> DownloadPlatform.XUNLEI
    SharePlatform.BAIDU -> DownloadPlatform.BAIDU
    SharePlatform.C139 -> DownloadPlatform.C139
    SharePlatform.PAN123 -> DownloadPlatform.PAN123
    SharePlatform.PAN115 -> DownloadPlatform.PAN115
    SharePlatform.GUANGYA -> DownloadPlatform.GUANGYA
    SharePlatform.ILANZOU -> DownloadPlatform.ILANZOU
    SharePlatform.LANZOU -> DownloadPlatform.LANZOU
    SharePlatform.GITHUB -> null
    SharePlatform.CNB -> null
    SharePlatform.GITEE -> null
    SharePlatform.CTFILE -> null
}

fun VideoPlatform.toLoginTarget(openManage: Boolean = false): LoginTarget =
    LoginTarget.Video(this, openManage)
