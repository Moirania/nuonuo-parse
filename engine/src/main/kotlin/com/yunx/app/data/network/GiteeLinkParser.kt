/*
 * 糯糯（NuoNuo）扩展：Gitee（gitee.com）链接识别
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.network

import java.net.URI
import java.net.URLDecoder

sealed class GiteeLinkType {
    data class Repository(
        val repoPath: String,
        val ref: String? = null,
        val subPath: String? = null,
    ) : GiteeLinkType()

    data class User(val username: String) : GiteeLinkType()

    data class DirectFile(val url: String, val fileName: String) : GiteeLinkType()
}

object GiteeLinkParser {
    private val urlRegex = Regex("""https?://(?:www\.)?gitee\.com/[^\s]+""", RegexOption.IGNORE_CASE)

    private val reservedFirstSegments = setOf(
        "about", "login", "register", "logout", "settings", "explore", "search", "api",
        "organizations", "orgs", "features", "help", "enterprises", "events",
        "dashboard", "profile", "projects", "repositories", "releases", "marketplace",
        "gvp", "vip", "education", "mobile", "static", "assets", "cdn-cgi", "users",
    )

    fun parse(text: String): GiteeLinkType? {
        val rawUrl = urlRegex.find(text.trim())?.value
            ?.trimEnd('。', '，', ',', '；', ';', ')', ']', '}', '"', '\'') ?: return null
        return parseUrl(rawUrl)
    }

    private fun parseUrl(rawUrl: String): GiteeLinkType? {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
        val host = uri.host.orEmpty().lowercase()
        if (host != "gitee.com" && host != "www.gitee.com") return null
        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotBlank() }.map { seg ->
            runCatching { URLDecoder.decode(seg.replace("+", "%2B"), "UTF-8") }.getOrDefault(seg)
        }
        if (segments.isEmpty()) return null

        // 文件直链（raw / release 附件）识别（raw.giteeusercontent.com 单独兜底）
        val dashRepo = segments.size >= 2
        if (dashRepo) {
            val owner = segments[0]
            val repoSeg = segments[1].let { if (it.endsWith(".git", ignoreCase = true)) it.dropLast(4) else it }
            val repoPath = "$owner/$repoSeg"
            val rest = segments.drop(2)

            if (rest.isNotEmpty() && rest[0] == "raw" && rest.size >= 3) {
                val ref = rest[1]
                val filePath = rest.drop(2).joinToString("/")
                val cleanUrl = "https://gitee.com/$repoPath/raw/${encodeSeg(ref)}/${encodePath(filePath)}"
                return GiteeLinkType.DirectFile(cleanUrl, cleanFileName(rest.last()))
            }
            if (rest.size >= 4 && rest[0] == "releases" && rest[1] == "download") {
                val tag = rest[2]
                val fileName = cleanFileName(rest.drop(3).joinToString("/"))
                val cleanUrl = "https://gitee.com/$repoPath/releases/download/${encodeSeg(tag)}/${encodePath(rest.drop(3).joinToString("/"))}"
                return GiteeLinkType.DirectFile(cleanUrl, fileName)
            }
            if (rest.size >= 3 && rest[0] == "blob") {
                val ref = rest[1]
                val filePath = rest.drop(2).joinToString("/")
                val rawDirect = "https://gitee.com/$repoPath/raw/${encodeSeg(ref)}/${encodePath(filePath)}"
                return GiteeLinkType.DirectFile(rawDirect, cleanFileName(rest.last()))
            }
            if (rest.size >= 2 && rest[0] == "tree") {
                val ref = rest[1]
                val subPath = rest.drop(2).joinToString("/").ifBlank { null }
                if (owner.lowercase() !in reservedFirstSegments) {
                    return GiteeLinkType.Repository(repoPath, ref, subPath)
                }
                return null
            }
            // releases 列表页 / 普通仓库链接
            if (rest.isEmpty() || rest[0] == "releases") {
                if (owner.lowercase() !in reservedFirstSegments) return GiteeLinkType.Repository(repoPath)
            }
            return null
        }

        if (segments[0].lowercase() in reservedFirstSegments) return null
        val single = segments[0]
        return if (single.endsWith(".git", ignoreCase = true)) {
            // 单段 .git 无 owner，不处理
            null
        } else {
            GiteeLinkType.User(single)
        }
    }

    private fun cleanFileName(raw: String): String {
        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        return decoded.substringBefore('?').ifBlank { "gitee_file" }
    }

    private fun encodeSeg(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun encodePath(p: String): String =
        p.split('/').filter { it.isNotBlank() }.joinToString("/") { encodeSeg(it) }
}
