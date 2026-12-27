/*
 * 糯糯（NuoNuo）扩展：CNB（cnb.cool）链接识别
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.network

import java.net.URI
import java.net.URLDecoder

sealed class CnbLinkType {
    /** 仓库（repoPath 可含多级子组，如 cnb/skills/cnb-skill）；ref/subPath 来自 /-/tree/... 链接 */
    data class Repository(val repoPath: String, val ref: String? = null, val subPath: String? = null) : CnbLinkType()

    /** 组织 / 团队 / 用户空间（如 https://cnb.cool/cnb），展示公开仓库列表 */
    data class Group(val slug: String) : CnbLinkType()

    /** 文件 raw 直链 / Release 附件直链 / blob 文件页 → 直接弹下载确认 */
    data class DirectFile(val url: String, val fileName: String) : CnbLinkType()
}

object CnbLinkParser {
    private val urlRegex = Regex("""https?://(?:www\.)?cnb\.cool/[^\s]+""", RegexOption.IGNORE_CASE)

    private val reservedFirstSegments = setOf(
        "about", "login", "register", "logout", "settings", "explore", "search", "ranks",
        "docs", "images", "_next", "api", "user", "users", "dashboard", "marketplace",
        "packages", "enterprise", "help", "terms", "privacy", "110", "assets", "static",
        "favicon.ico", "robots.txt", "sitemap.xml", "index.html", "open", "runner",
    )

    fun parse(text: String): CnbLinkType? {
        val rawUrl = urlRegex.find(text.trim())?.value
            ?.trimEnd('。', '，', ',', '；', ';', ')', ']', '}', '"', '\'') ?: return null
        return parseUrl(rawUrl)
    }

    private fun parseUrl(rawUrl: String): CnbLinkType? {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
        if (!uri.host.orEmpty().equals("cnb.cool", ignoreCase = true) &&
            !uri.host.orEmpty().equals("www.cnb.cool", ignoreCase = true)
        ) return null

        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotBlank() }.map { seg ->
            runCatching { URLDecoder.decode(seg, "UTF-8") }.getOrDefault(seg)
        }
        if (segments.isEmpty()) return null
        val cleanBase = "https://cnb.cool/${segments.joinToString("/") { encodeSegment(it) }}"

        val dashIdx = segments.indexOf("-")
        if (dashIdx > 0) {
            val repoSegs = segments.take(dashIdx)
            val rest = segments.drop(dashIdx + 1)
            val repoPath = repoSegs.joinToString("/")

            // /-/git/raw/<ref>/<file...>
            if (rest.size >= 4 && rest[0] == "git" && rest[1] == "raw") {
                val fileName = cleanFileName(rest.last())
                return CnbLinkType.DirectFile(rawUrl, fileName)
            }
            // /-/releases/download/<tag>/<file...>
            if (rest.size >= 4 && rest[0] == "releases" && rest[1] == "download") {
                val fileName = cleanFileName(rest.drop(3).joinToString("/"))
                return CnbLinkType.DirectFile(rawUrl, fileName)
            }
            // /-/blob/<ref>/<file...> → 直接下载该文件
            if (rest.size >= 3 && rest[0] == "blob") {
                val afterRef = rest.drop(2)
                val fileName = cleanFileName(afterRef.last())
                val rawDirect = "https://cnb.cool/${repoSegs.joinToString("/")}/-/git/raw/${rest.drop(1).joinToString("/") { encodeSegment(it) }}"
                return CnbLinkType.DirectFile(rawDirect, fileName)
            }
            // /-/tree/<ref>/<dir...>
            if (rest.size >= 2 && rest[0] == "tree") {
                return CnbLinkType.Repository(
                    repoPath = repoPath,
                    ref = rest[1],
                    subPath = rest.drop(2).joinToString("/").ifBlank { null },
                )
            }
            // 其余 /-/releases/tag/... 等页面：进入仓库首页
            if (!reservedFirstSegments.contains(repoSegs.first().lowercase())) {
                return CnbLinkType.Repository(repoPath)
            }
            return null
        }

        if (reservedFirstSegments.contains(segments.first().lowercase())) return null
        val cleanedSegs = segments.toMutableList()
        if (cleanedSegs.last().endsWith(".git", ignoreCase = true)) {
            cleanedSegs[cleanedSegs.lastIndex] = cleanedSegs.last().dropLast(4)
        }
        if (cleanedSegs.any { it.isBlank() }) return null
        return if (cleanedSegs.size == 1) {
            CnbLinkType.Group(cleanedSegs[0])
        } else {
            CnbLinkType.Repository(cleanedSegs.joinToString("/"))
        }
    }

    private fun cleanFileName(name: String): String {
        val decoded = runCatching { URLDecoder.decode(name, "UTF-8") }.getOrDefault(name)
        return decoded.ifBlank { "cnb_file" }
    }

    private fun encodeSegment(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
