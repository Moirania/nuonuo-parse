/*
 * 糯糯（NuoNuo）扩展：城通网盘（ctfile.com）分享链接与提取码识别
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.network

import java.net.URI
import java.net.URLDecoder

data class CtfileLink(
    /** file / dir / list / share（与官方网页 /url/resource 的 kind 参数一致） */
    val kind: String,
    /** 分享资源 ID（如 28400201-1312261798-83af37 或官方加密 t- 令牌） */
    val id: String,
    val passcode: String,
    val initialFolderId: String,
    val initialFolderKey: String,
    val typeId: String,
    val origin: String,
    val originalUrl: String,
)

object CtfileLinkParser {
    private val urlRegex = Regex("""(?:https?://|ctfile://)[^\s]+""", RegexOption.IGNORE_CASE)

    private val kindAliases = mapOf(
        "f" to "file", "file" to "file",
        "d" to "dir", "dir" to "dir",
        "l" to "list", "list" to "list",
        "s" to "share", "share" to "share",
    )

    private val passcodeTextRegex = Regex("""(?:访问密码|提取码|访问码|密码)\s*[:：]\s*([A-Za-z0-9]{3,16})""")

    fun parse(text: String, pwd: String? = null): CtfileLink? {
        val rawMatch = urlRegex.find(text.trim())?.value
            ?.substringBefore('（')?.trimEnd('。', '，', ',', '；', ';', ')', '）', ']', '】', '}', '"', '\'') ?: return null
        val normalized = when {
            rawMatch.startsWith("ctfile://", ignoreCase = true) -> {
                val rest = rawMatch.substringAfter("ctfile://")
                when {
                    rest.startsWith("http://", true) || rest.startsWith("https://", true) -> rest
                    rest.startsWith("f/") || rest.startsWith("d/") || rest.startsWith("s/") ||
                        rest.startsWith("l/") || rest.startsWith("file/") || rest.startsWith("dir/") ->
                        "https://www.ctfile.com/$rest"
                    else -> "https://www.ctfile.com/f/$rest"
                }
            }
            else -> rawMatch
        }
        val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
        val host = uri.host.orEmpty().lowercase()
        val isCtHost = host == "ctfile.com" || host.endsWith(".ctfile.com") || host.contains("ctfile")
        if (!isCtHost) return null

        // 兼容官方新版前端 hash 路由：/#/d/<id>?folder_id=...
        val hash = uri.rawFragment.orEmpty()
        val (pathPart, queryString) = if (hash.startsWith("/")) {
            val qIdx = hash.indexOf('?')
            val hPath = if (qIdx >= 0) hash.substring(0, qIdx) else hash
            val hQuery = if (qIdx >= 0) hash.substring(qIdx + 1) else ""
            Pair(hPath, mergeQuery(uri.rawQuery.orEmpty(), hQuery))
        } else {
            Pair(uri.rawPath.orEmpty(), uri.rawQuery.orEmpty())
        }

        val segs = pathPart.split('/').filter { it.isNotBlank() }.map { decodeSeg(it) }
        if (segs.size < 2) return null
        val kind = kindAliases[segs[0].lowercase()] ?: return null
        val id = segs.drop(1).joinToString("/")
        if (id.isBlank()) return null

        val q = parseQuery(queryString)
        val passFromUrl = q["p"] ?: q["passcode"]
        val passFromText = passcodeTextRegex.find(text)?.groupValues?.getOrNull(1)
        val passcode = listOf(passFromUrl, pwd?.takeIf { it.isNotBlank() }, passFromText)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()

        val originHost = host.ifBlank { "www.ctfile.com" }
        val origin = "https://$originHost"
        return CtfileLink(
            kind = kind,
            id = id,
            passcode = passcode,
            initialFolderId = q["folder_id"] ?: q["d"] ?: "0",
            initialFolderKey = q["fk"].orEmpty(),
            typeId = q["type_id"] ?: "0",
            origin = origin,
            originalUrl = normalized,
        )
    }

    private fun mergeQuery(a: String, b: String): String = when {
        a.isBlank() -> b
        b.isBlank() -> a
        else -> "$a&$b"
    }

    private fun parseQuery(q: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        if (q.isBlank()) return map
        q.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            if (idx < 0) map[decodeSeg(pair)] = "" else map[decodeSeg(pair.substring(0, idx))] = decodeSeg(pair.substring(idx + 1))
        }
        return map
    }

    private fun decodeSeg(s: String): String =
        runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
}
