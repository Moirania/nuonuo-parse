/*
 * 糯糯（NuoNuo）扩展：GitHub / CNB / Gitee / 城通网盘 Token 本地存储与校验
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

sealed class TokenValidateResult {
    data class Success(val accountLabel: String) : TokenValidateResult()
    data class Failure(val message: String) : TokenValidateResult()
}

/**
 * 统一保存代码托管 / 扩展平台的访问令牌：
 * - GitHub 复用引擎原有 [GitHubTokenStore]（与下载器、AuthBackupManager 完全兼容）；
 * - CNB、Gitee、城通保存于同一私有 SharedPreferences，仅在请求对应平台接口时携带。
 */
object PlatformTokenStore {
    const val PLATFORM_GITHUB = "github"
    const val PLATFORM_CNB = "cnb"
    const val PLATFORM_GITEE = "gitee"
    const val PLATFORM_CTFILE = "ctfile"

    private const val PREFS = "yunx_settings"

    fun get(context: Context, platformKey: String): String? {
        if (platformKey == PLATFORM_GITHUB) return GitHubTokenStore.getToken(context)
        val key = keyOf(platformKey) ?: return null
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, null)?.takeIf { it.isNotBlank() }
    }

    fun set(context: Context, platformKey: String, token: String?): Boolean {
        if (platformKey == PLATFORM_GITHUB) return GitHubTokenStore.setToken(context, token)
        val key = keyOf(platformKey) ?: return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val clean = token?.trim().orEmpty()
        return if (clean.isEmpty()) {
            prefs.edit().remove(key).apply()
            true
        } else {
            prefs.edit().putString(key, clean).apply()
            true
        }
    }

    fun has(context: Context, platformKey: String): Boolean = get(context, platformKey) != null

    private fun keyOf(platformKey: String): String? = when (platformKey) {
        PLATFORM_CNB -> "cnb_access_token"
        PLATFORM_GITEE -> "gitee_access_token"
        PLATFORM_CTFILE -> "ctfile_session_token"
        else -> null
    }

    fun maskToken(token: String?): String {
        val t = token.orEmpty()
        if (t.length < 8) return if (t.isBlank()) "" else "已设置（****）"
        return "${t.take(3)}****${t.takeLast(4)}"
    }

    /** 校验并返回账号展示名；失败给出明确中文原因，绝不落盘无效 Token。 */
    suspend fun validateToken(
        platformKey: String,
        token: String,
        client: OkHttpClient = HttpClients.apiClient(),
    ): TokenValidateResult = withContext(Dispatchers.IO) {
        val clean = normalizeToken(token)
        if (clean.isBlank()) return@withContext TokenValidateResult.Failure("令牌不能为空")
        runCatching {
            when (platformKey) {
                PLATFORM_GITHUB -> {
                    when (val r = GitHubApi(clientProvider = { client }).validateToken(clean)) {
                        is TokenCheck.Valid -> TokenValidateResult.Success(r.login)
                        TokenCheck.Invalid -> TokenValidateResult.Failure("GitHub 拒绝了该令牌（401）：令牌无效、已过期或未勾选所需权限")
                        TokenCheck.Unknown -> TokenValidateResult.Failure("暂时无法完成验证（可能是网络波动或 GitHub 限流），请稍后重试")
                    }
                }
                PLATFORM_CNB -> {
                    val req = Request.Builder()
                        .url("https://api.cnb.cool/user")
                        .header("Authorization", "Bearer $clean")
                        .header("Accept", "application/json")
                        .header("User-Agent", "NuoNuo-Android")
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (resp.code == 401) {
                            TokenValidateResult.Failure("CNB 拒绝了该令牌（401）：令牌无效、已过期或缺少读取权限")
                        } else if (!resp.isSuccessful) {
                            TokenValidateResult.Failure("CNB 验证请求失败（HTTP ${resp.code}），请稍后重试")
                        } else {
                            val obj = runCatching { JSONObject(body) }.getOrNull()
                            val name = obj?.optString("username")?.takeIf { it.isNotBlank() }
                                ?: obj?.optString("nickname")?.takeIf { it.isNotBlank() }
                                ?: obj?.optString("login")?.takeIf { it.isNotBlank() }
                            if (name != null) TokenValidateResult.Success(name)
                            else TokenValidateResult.Failure("CNB 返回数据异常，未确认到登录用户")
                        }
                    }
                }
                PLATFORM_GITEE -> {
                    val url = "https://gitee.com/api/v5/user".toHttpUrl().newBuilder()
                        .addQueryParameter("access_token", clean)
                        .build()
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "NuoNuo-Android")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (resp.code == 401 || resp.code == 400) {
                            TokenValidateResult.Failure("Gitee 拒绝了该私人令牌：无效、已过期或未授权")
                        } else if (resp.code == 403) {
                            TokenValidateResult.Failure("Gitee 请求受限（HTTP 403）：当前网络出口 IP 限流或令牌权限不足，可稍后重试")
                        } else if (!resp.isSuccessful) {
                            TokenValidateResult.Failure("Gitee 验证请求失败（HTTP ${resp.code}），请稍后重试")
                        } else {
                            val obj = runCatching { JSONObject(body) }.getOrNull()
                            val login = obj?.optString("login")?.takeIf { it.isNotBlank() }
                                ?: obj?.optString("name")?.takeIf { it.isNotBlank() }
                            if (login != null) TokenValidateResult.Success(login)
                            else TokenValidateResult.Failure("Gitee 返回数据异常，未确认到登录用户")
                        }
                    }
                }
                PLATFORM_CTFILE -> {
                    val req = Request.Builder()
                        .url("https://api.ctfile.com/url/common")
                        .header("Authorization", "Bearer $clean")
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/130.0.0.0 Mobile Safari/537.36")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (resp.code == 401) {
                            TokenValidateResult.Failure("城通拒绝了该 session_token（401）：已过期或无效，请重新登录网页版后获取")
                        } else if (!resp.isSuccessful) {
                            TokenValidateResult.Failure("城通验证请求失败（HTTP ${resp.code}），请稍后重试")
                        } else {
                            val data = runCatching { JSONObject(body).optJSONObject("data") }.getOrNull()
                            val user = data?.optJSONObject("user")
                            val uid = user?.optLong("id", 0L) ?: 0L
                            if (uid > 0L) {
                                val name = user?.optString("username").orEmpty().ifBlank { "UID $uid" }
                                TokenValidateResult.Success(name)
                            } else {
                                TokenValidateResult.Failure("未识别为已登录的城通会话，请确认粘贴的是登录后的 session_token")
                            }
                        }
                    }
                }
                else -> TokenValidateResult.Failure("未知平台")
            }
        }.getOrElse {
            TokenValidateResult.Failure("网络连接失败：${it.message ?: it.javaClass.simpleName}")
        }
    }

    fun normalizeToken(raw: String): String {
        var t = raw.trim()
        if (t.startsWith("Bearer ", ignoreCase = true)) t = t.substring(7).trim()
        else if (t.startsWith("token ", ignoreCase = true)) t = t.substring(6).trim()
        return t
    }
}
