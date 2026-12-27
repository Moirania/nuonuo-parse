/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import androidx.annotation.DrawableRes
import com.yunx.app.data.network.BaiduConstants
import com.yunx.app.data.network.C139Constants
import com.yunx.app.data.network.Pan115Constants
import com.yunx.app.data.network.Pan123Constants
import com.yunx.app.data.network.QuarkConstants
import com.yunx.app.data.network.UCConstants
import com.yunx.app.data.network.XunleiWebCredential
import com.yunx.app.R as EngineR

enum class LoginMode {
    /** 网页登录后读取 Cookie */
    WEB_COOKIE,

    /** 网页登录后读取 localStorage 里的 authorToken（123 云盘） */
    WEB_PAN123,

    /** 网页登录后读取 localStorage 里的迅雷网页凭据 */
    WEB_XUNLEI,

    /** 账号密码登录（蓝奏云、蓝奏云优享版） */
    PASSWORD,

    /** 光鸭云盘：账号密码 / 短信验证码 */
    GUANGYA,
}

enum class LoginPlatform(
    val label: String,
    @DrawableRes val logoRes: Int,
    val mode: LoginMode,
    val loginUrl: String,
    val manualHint: String,
    val tutorial: List<String>,
) {
    QUARK(
        label = "夸克网盘",
        logoRes = EngineR.drawable.logo_quark,
        mode = LoginMode.WEB_COOKIE,
        loginUrl = QuarkConstants.LOGIN_URL,
        manualHint = "粘贴夸克网盘网页版的完整 Cookie（包含 __puus、__pus 等字段）",
        tutorial = listOf(
            "在下面的网页里用夸克 App 扫码或手机号登录。",
            "登录成功后回到本页，点右上角「保存登录」。",
            "也可以点右上角的手动按钮，直接粘贴 Cookie。",
        ),
    ),
    UC(
        label = "UC 网盘",
        logoRes = EngineR.drawable.logo_uc,
        mode = LoginMode.WEB_COOKIE,
        loginUrl = UCConstants.LOGIN_URL,
        manualHint = "粘贴 UC 网盘网页版的完整 Cookie",
        tutorial = listOf(
            "在下面的网页里登录 UC 网盘。",
            "登录成功后回到本页，点右上角「保存登录」。",
        ),
    ),
    XUNLEI(
        label = "迅雷云盘",
        logoRes = EngineR.drawable.logo_xunlei,
        mode = LoginMode.WEB_XUNLEI,
        loginUrl = XunleiWebCredential.LOGIN_URL,
        manualHint = "粘贴迅雷网页版登录凭据（JSON 或 access_token）",
        tutorial = listOf(
            "在下面的网页里登录迅雷账号（扫码或手机号）。",
            "登录成功后回到本页，点右上角「保存登录」。",
            "页面会以电脑版形式打开，登录态保存在网页的 localStorage 里。",
        ),
    ),
    BAIDU(
        label = "百度网盘",
        logoRes = EngineR.drawable.logo_baidu,
        mode = LoginMode.WEB_COOKIE,
        loginUrl = BaiduConstants.LOGIN_URL,
        manualHint = "粘贴百度网盘网页版的完整 Cookie（至少包含 BDUSS 与 STOKEN）",
        tutorial = listOf(
            "在下面的网页里登录百度账号。",
            "登录成功后回到本页，点右上角「保存登录」。",
            "需要同时拿到 pan.baidu.com 和 baidu.com 的 Cookie，直接点保存即可。",
        ),
    ),
    C139(
        label = "139 云盘",
        logoRes = EngineR.drawable.logo_c139,
        mode = LoginMode.WEB_COOKIE,
        loginUrl = C139Constants.LOGIN_URL,
        manualHint = "粘贴 139 云盘网页版的完整 Cookie",
        tutorial = listOf(
            "在下面的网页里登录中国移动账号。",
            "登录成功后回到本页，点右上角「保存登录」。",
        ),
    ),
    PAN123(
        label = "123 云盘",
        logoRes = EngineR.drawable.logo_123pan,
        mode = LoginMode.WEB_PAN123,
        loginUrl = Pan123Constants.WEB_LOGIN_URL,
        manualHint = "粘贴 123 云盘的 authorToken（JWT）",
        tutorial = listOf(
            "在下面的网页里登录 123 云盘。",
            "登录成功后回到本页，点右上角「保存登录」。",
            "登录态保存在网页 localStorage 的 authorToken 里，应用会自动读取。",
        ),
    ),
    PAN115(
        label = "115 网盘",
        logoRes = EngineR.drawable.logo_pan115,
        mode = LoginMode.WEB_COOKIE,
        loginUrl = Pan115Constants.WEB_LOGIN_URL,
        manualHint = "粘贴 115 网盘网页版的完整 Cookie（包含 UID、CID、SEID）",
        tutorial = listOf(
            "在下面的网页里登录 115 账号。",
            "登录成功后回到本页，点右上角「保存登录」。",
        ),
    ),
    GUANGYA(
        label = "光鸭云盘",
        logoRes = EngineR.drawable.logo_guangya,
        mode = LoginMode.GUANGYA,
        loginUrl = "",
        manualHint = "",
        tutorial = listOf(
            "输入光鸭云盘的手机号和密码登录，也可以切换到短信验证码登录。",
            "登录成功后会自动保存账号信息。",
        ),
    ),
    ILANZOU(
        label = "蓝奏云优享版",
        logoRes = EngineR.drawable.logo_ilanzou,
        mode = LoginMode.PASSWORD,
        loginUrl = "",
        manualHint = "",
        tutorial = listOf(
            "输入蓝奏云优享版的账号和密码登录。",
        ),
    ),
    LANZOU(
        label = "蓝奏云",
        logoRes = EngineR.drawable.logo_lanzou,
        mode = LoginMode.PASSWORD,
        loginUrl = "",
        manualHint = "",
        tutorial = listOf(
            "输入蓝奏云账号和密码登录。",
        ),
    ),
}
