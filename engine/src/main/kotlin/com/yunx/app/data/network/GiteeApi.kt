/*
 * 糯糯（NuoNuo）扩展：Gitee（gitee.com）公开/令牌仓库接口
 * SPDX-License-Identifier: AGPL-3.0-or-later
 *
 * 通道说明：
 * - 配置了 Gitee 私人令牌：优先走官方 OpenAPI v5（`gitee.com/api/v5`），可绕开匿名 IP 限流并读取精确文件大小；
 * - 未配置令牌：走 Gitee 网页自身使用的公开 JSON/HTML 接口（`/tree/<ref>?json=1`、`/branches.json`、
 *   `/releases` HTML、`/raw/...` 302 签名直链），避开 `api/v5` 匿名 403 限流。
 * - Gitee 源码 zip 打包页带图形验证码，故不生成源码 zip 虚拟项，只提供真实可用的单文件 raw 与 Release 附件直链。
 */
package com.yunx.app.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class GiteeEntry(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val size: Long,
    /** OpenAPI v5 直接给出的下载地址（若有），匿名模式为空 */
    val downloadUrl: String? = null,
)

data class GiteeRepoInfo(
    val repoPath: String,
    val name: String,
    val defaultBranch: String,
    val description: String,
    val pushedAt: String?,
    val fork: Boolean = false,
)

data class GiteeReleaseAsset(
    val name: String,
    val size: Long,
    val downloadUrl: String,
)

data class GiteeRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val prerelease: Boolean,
    val draft: Boolean = false,
    val publishedAt: String?,
    val assets: List<GiteeReleaseAsset>,
)

data class GiteeReleasePage(
    val items: List<GiteeRelease>,
    val hasMore: Boolean,
)

data class GiteeRepoSummary(
    val fullName: String,
    val description: String,
    val pushedAt: String?,
)

class GiteeApi(
    private val tokenProvider: () -> String? = { null },
    private val clientProvider: () -> OkHttpClient = { HttpClients.apiClient() },
) {
    private val client get() = clientProvider()

    private val readmeNameCache = ConcurrentHashMap<String, String>()
    private val readmeBodyCache = ConcurrentHashMap<String, String>()
    private val dirCache = ConcurrentHashMap<String, Pair<Long, List<GiteeEntry>>>()
    private val cacheTtlMs = 60_000L

    fun clearCache() {
        dirCache.clear()
        readmeBodyCache.clear()
    }

    companion object {
        const val WEB_BASE = "https://gitee.com"
        const val DESKTOP_UA =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun encodeSegment(s: String): String =
            URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun encodePath(path: String): String =
            path.split('/').filter { it.isNotBlank() }.joinToString("/") { encodeSegment(it) }

        fun rawUrl(repoPath: String, ref: String, filePath: String): String =
            "$WEB_BASE/${encodePath(repoPath)}/raw/${encodeSegment(ref)}/${encodePath(filePath)}"

        fun releaseDownloadUrl(repoPath: String, tag: String, fileName: String): String =
            "$WEB_BASE/${encodePath(repoPath)}/releases/download/${encodeSegment(tag)}/${encodePath(fileName)}"
    }

    private fun token(): String? = tokenProvider()?.trim()?.takeIf { it.isNotBlank() }

    private fun basicWebBuilder(url: String, referer: String): Request.Builder = Request.Builder()
        .url(url)
        .header("User-Agent", DESKTOP_UA)
        .header("Accept", "application/json")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Cookie", "skip_mobile=true; gitee_locale=zh-CN")
        .header("Referer", referer)
        .get()

    private suspend fun fetchBody(
        url: String,
        referer: String,
        acceptJson: Boolean = true,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = if (acceptJson) basicWebBuilder(url, referer) else Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Cookie", "skip_mobile=true; gitee_locale=zh-CN")
                .header("Referer", referer)
                .get()
            token()?.let { t ->
                // 网页 Cookie 接口不支持 OAuth token 时忽略该头；带 Authorization 不影响匿名 Cookie 参数
                reqBuilder.header("X-Gitee-Access-Token", t)
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull()
    }

    private suspend fun apiGetJson(url: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NuoNuo-Android")
            .header("Accept", "application/json")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }.getOrElse { -1 to "" }
    }

    private fun apiV5Url(path: String, params: Map<String, String> = emptyMap()): String {
        val builder = "$WEB_BASE/api/v5$path".toHttpUrl().newBuilder()
        val t = token()
        if (t != null) builder.addQueryParameter("access_token", t)
        params.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    suspend fun getDefaultBranch(repoPath: String): String? = getRepoInfo(repoPath)?.defaultBranch

    suspend fun getRepoInfo(repoPath: String): GiteeRepoInfo? {
        if (token() != null) {
            val (code, body) = apiGetJson(apiV5Url("/repos/${encodePath(repoPath)}"))
            if (code == 200) {
                runCatching {
                    val o = JSONObject(body)
                    return GiteeRepoInfo(
                        repoPath = o.optString("full_name").ifBlank { repoPath },
                        name = o.optString("name").ifBlank { repoPath.substringAfterLast('/') },
                        defaultBranch = o.optString("default_branch").ifBlank { "master" },
                        description = o.optString("description"),
                        pushedAt = o.optString("pushed_at").takeIf { it.isNotBlank() },
                        fork = o.optBoolean("fork", false),
                    )
                }
            }
        }
        // 匿名：优先 /branches.json 里的 is_default 分支
        val branchJson = fetchBody(
            "$WEB_BASE/${encodePath(repoPath)}/branches.json",
            referer = "$WEB_BASE/${encodePath(repoPath)}",
        )
        var branch: String? = null
        if (!branchJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONObject(branchJson).optJSONArray("branches")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val b = arr.optJSONObject(i) ?: continue
                        if (b.optBoolean("is_default")) {
                            branch = b.optString("name").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                    if (branch == null && arr.length() > 0) {
                        branch = arr.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() }
                    }
                }
            }
        }
        // 兜底：?skip_mobile=true 机器可读文本（含 Default Branch 与 README 原文）
        val infoText = fetchBody(
            "$WEB_BASE/${encodePath(repoPath)}?skip_mobile=true",
            referer = "$WEB_BASE/${encodePath(repoPath)}",
            acceptJson = false,
        )
        var desc = ""
        var readmeText: String? = null
        if (infoText != null && infoText.trimStart().startsWith("#")) {
            if (branch == null) {
                branch = Regex("""\*\*Default Branch\*\*:\s*([^\s\r\n]+)""")
                    .find(infoText)?.groupValues?.getOrNull(1)?.trim()
            }
            desc = Regex("""\*\*Description\*\*:\s*([^\r\n]+)""")
                .find(infoText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val mdIdx = infoText.indexOf("\n## README\n")
            if (mdIdx >= 0) {
                readmeText = infoText.substring(mdIdx + "\n## README\n".length).trim()
            }
        }
        if (branch == null) return null
        val repoName = repoPath.substringAfterLast('/')
        val info = GiteeRepoInfo(
            repoPath = repoPath,
            name = repoName,
            defaultBranch = branch,
            description = desc,
            pushedAt = null,
            fork = false,
        )
        if (!readmeText.isNullOrBlank()) {
            readmeBodyCache["$repoPath@${info.defaultBranch}"] = readmeText
        }
        return info
    }

    suspend fun listDir(
        repoPath: String,
        ref: String,
        dirPath: String = "",
        forceRefresh: Boolean = false,
    ): List<GiteeEntry>? {
        val cacheKey = "$repoPath@$ref:$dirPath"
        if (!forceRefresh) {
            dirCache[cacheKey]?.let {
                if (System.currentTimeMillis() - it.first < cacheTtlMs) return it.second
            }
        }
        val entries: List<GiteeEntry>? = if (token() != null) {
            val subPath = if (dirPath.isBlank()) "" else "/${encodePath(dirPath)}"
            val (code, body) = apiGetJson(apiV5Url("/repos/${encodePath(repoPath)}/contents$subPath", mapOf("ref" to ref)))
            if (code == 200 && body.trimStart().startsWith("[")) {
                runCatching {
                    val arr = JSONArray(body)
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        GiteeEntry(
                            name = o.optString("name"),
                            path = o.optString("path"),
                            isDir = o.optString("type") == "dir",
                            size = o.optLong("size", -1L),
                            downloadUrl = o.optString("download_url").takeIf { it.isNotBlank() },
                        )
                    }.sortedWith(compareByDescending<GiteeEntry> { it.isDir }.thenBy { it.name.lowercase() })
                }.getOrNull()
            } else {
                null
            }
        } else null

        val result = entries ?: run {
            val encodedDir = if (dirPath.isBlank()) "" else "/${encodePath(dirPath)}"
            val url = "$WEB_BASE/${encodePath(repoPath)}/tree/${encodeSegment(ref)}$encodedDir?json=1"
            val body = fetchBody(url, referer = "$WEB_BASE/${encodePath(repoPath)}/tree/${encodeSegment(ref)}")
            if (body.isNullOrBlank() || !body.trimStart().startsWith("{")) return null
            runCatching {
                val root = JSONObject(body)
                val readmeObj = root.optJSONObject("readme")
                readmeObj?.optString("name")?.takeIf { it.isNotBlank() }?.let {
                    readmeNameCache["$repoPath@$ref"] = it
                }
                val tree = root.optJSONObject("tree") ?: return@run emptyList()
                val out = mutableListOf<GiteeEntry>()
                val folders = tree.optJSONArray("folders")
                if (folders != null) {
                    for (i in 0 until folders.length()) {
                        val o = folders.optJSONObject(i) ?: continue
                        val raw = o.optString("raw_path")
                        val name = o.optString("name")
                        val fullPath = normalizeTreePath(raw, dirPath)
                        val displayName = o.optString("simplified_name")
                            .takeIf { it.isNotBlank() }
                            ?.let { prefix -> prefix + name }
                            ?: name
                        out.add(GiteeEntry(name = displayName.ifBlank { fullPath }, path = fullPath, isDir = true, size = -1L))
                    }
                }
                val files = tree.optJSONArray("files")
                if (files != null) {
                    for (i in 0 until files.length()) {
                        val o = files.optJSONObject(i) ?: continue
                        val raw = o.optString("raw_path")
                        val name = o.optString("name")
                        val fullPath = normalizeTreePath(raw, dirPath)
                        out.add(GiteeEntry(name = name.ifBlank { fullPath.substringAfterLast('/') }, path = fullPath, isDir = false, size = -1L))
                    }
                }
                out.sortedWith(compareByDescending<GiteeEntry> { it.isDir }.thenBy { it.name.lowercase() })
            }.getOrNull()
        }
        if (result != null) dirCache[cacheKey] = System.currentTimeMillis() to result
        return result
    }

    private fun normalizeTreePath(rawPath: String, currentDir: String): String {
        val clean = rawPath.trim('/')
        if (clean.isBlank()) return currentDir
        if (currentDir.isBlank()) return clean
        return if (clean == currentDir || clean.startsWith("$currentDir/")) clean else "$currentDir/$clean"
    }

    suspend fun getReadme(repoPath: String, ref: String): String? {
        val cacheKey = "$repoPath@$ref"
        readmeBodyCache[cacheKey]?.let { return it }
        val candidates = linkedSetOf(
            readmeNameCache[cacheKey] ?: "README.md",
            "README.md",
            "README.zh-CN.md",
            "readme.md",
        )
        for (name in candidates) {
            val url = rawUrl(repoPath, ref, name)
            val text = fetchRawText(url, repoPath) ?: continue
            if (text.length < 3_000_000 && !looksLikeHtmlPage(text)) {
                readmeBodyCache[cacheKey] = text
                return text
            }
        }
        return null
    }

    private suspend fun fetchRawText(url: String, repoPath: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Referer", "$WEB_BASE/${encodePath(repoPath)}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                String(bytes, Charsets.UTF_8)
            }
        }.getOrNull()
    }

    private fun looksLikeHtmlPage(s: String): Boolean {
        val head = s.take(500).trimStart().lowercase()
        return head.startsWith("<!doctype html") || head.startsWith("<html")
    }

    suspend fun getReleases(repoPath: String, page: Int = 1): GiteeReleasePage? {
        if (token() != null) {
            val (code, body) = apiGetJson(
                apiV5Url("/repos/${encodePath(repoPath)}/releases", mapOf("page" to page.toString(), "per_page" to "20", "direction" to "desc"))
            )
            if (code == 200 && body.trimStart().startsWith("[")) {
                runCatching {
                    val arr = JSONArray(body)
                    val items = (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val tag = o.optString("tag_name").ifBlank { o.optString("tag") }
                        if (tag.isBlank()) return@mapNotNull null
                        val assets = mutableListOf<GiteeReleaseAsset>()
                        // v5 部分仓库返回 assets，或 attach_files 字段；若有则解析
                        val rawAssets = o.optJSONArray("assets") ?: o.optJSONArray("attach_files")
                        if (rawAssets != null) {
                            for (j in 0 until rawAssets.length()) {
                                val a = rawAssets.optJSONObject(j) ?: continue
                                val dl = a.optString("browser_download_url").ifBlank { a.optString("download_url") }
                                    .ifBlank { a.optString("url") }
                                if (dl.isBlank()) continue
                                val fname = a.optString("name").ifBlank { dl.substringAfterLast('/') }
                                assets.add(GiteeReleaseAsset(fname, a.optLong("size", -1L), dl))
                            }
                        }
                        // 若接口未内嵌附件，则下载链接回退用网页解析补齐（下方统一补齐）
                        GiteeRelease(
                            tagName = tag,
                            name = o.optString("name").ifBlank { tag },
                            body = o.optString("body"),
                            prerelease = o.optBoolean("prerelease", false),
                            draft = false,
                            publishedAt = o.optString("published_at").ifBlank { o.optString("created_at") }.takeIf { it.isNotBlank() },
                            assets = assets,
                        )
                    }
                    if (items.isNotEmpty() && items.all { it.assets.isEmpty() }) {
                        val htmlPage = fetchReleasesHtml(repoPath, page)
                        if (htmlPage != null) return htmlPage
                    }
                    return GiteeReleasePage(items, hasMore = items.size >= 20)
                }
            }
        }
        return fetchReleasesHtml(repoPath, page)
    }

    private suspend fun fetchReleasesHtml(repoPath: String, page: Int): GiteeReleasePage? {
        val url = "$WEB_BASE/${encodePath(repoPath)}/releases?page=$page"
        val html = fetchBody(url, referer = "$WEB_BASE/${encodePath(repoPath)}/releases", acceptJson = false) ?: return null
        if (!html.contains("release-tag-item")) return GiteeReleasePage(emptyList(), hasMore = false)
        val blocks = html.split(Regex("""class=["']release-tag-item["']""")).drop(1)
        val items = blocks.map { rawBlock ->
            // 截到下一个 release-body 收尾（块内已含下载列表）
            val block = rawBlock.substringBefore("<div class='releases-pager'")
            val tag = Regex("""data-tag=["']([^"']+)["']""").find(block)?.groupValues?.getOrNull(1).orEmpty()
            val prerelease = block.contains("pre-version") || block.contains("预览版本") || block.contains("预发布")
            val time = Regex("""data-commit-date=["']([^"']+)["']""").find(block)?.groupValues?.getOrNull(1)
                ?: Regex("""<span class=['"]release-time['"][^>]*>\s*([^<]+)\s*</span>""").find(block)?.groupValues?.getOrNull(1)?.trim()
            val bodyText = Regex("""<textarea[^>]*class=['"]content['"][^>]*>([\s\S]*?)</textarea>""").find(block)
                ?.groupValues?.getOrNull(1)?.let(::unescapeHtml)?.trim().orEmpty()
            val title = Regex("""class=['"]title['"][^>]*>\s*([^<]+?)\s*</a>""").find(block)?.groupValues?.getOrNull(1)?.trim() ?: tag
            val assetUrls = mutableListOf<String>()
            val hrefRe = Regex("""href=["']([^"']*?/releases/download/[^"']+)["']""")
            for (m in hrefRe.findAll(block)) {
                val h = unescapeHtml(m.groupValues[1]).trim()
                val abs = when {
                    h.startsWith("http://") || h.startsWith("https://") -> h
                    h.startsWith("/") -> WEB_BASE + h
                    else -> continue
                }
                if (abs !in assetUrls) assetUrls.add(abs)
            }
            val assets = assetUrls.map { u ->
                val lastSeg = u.substringBefore('?').trimEnd('/').substringAfterLast('/')
                val fname = runCatching { URLDecoder.decode(lastSeg, "UTF-8") }.getOrDefault(lastSeg)
                GiteeReleaseAsset(fname, -1L, u)
            }
            GiteeRelease(
                tagName = tag,
                name = title.ifBlank { tag },
                body = bodyText,
                prerelease = prerelease,
                publishedAt = time,
                assets = assets,
            )
        }.filter { it.tagName.isNotBlank() }
        val hasMore = Regex("""rel=["']next["']""").containsMatchIn(html)
        return GiteeReleasePage(items, hasMore)
    }

    private fun unescapeHtml(s: String): String = s
        .replace("&#x000A;", "\n")
        .replace("&#10;", "\n")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")

    suspend fun getUserRepos(username: String, page: Int = 1): Pair<List<GiteeRepoSummary>, Boolean>? {
        val (code, body) = apiGetJson(
            apiV5Url("/users/${encodeSegment(username)}/repos", mapOf("page" to page.toString(), "per_page" to "50"))
        )
        if (code != 200 || !body.trimStart().startsWith("[")) return null
        return runCatching {
            val arr = JSONArray(body)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val full = o.optString("full_name").ifBlank {
                    val ns = o.optJSONObject("namespace")?.optString("path").orEmpty()
                    val p = o.optString("path")
                    if (ns.isNotBlank() && p.isNotBlank()) "$ns/$p" else ""
                }
                if (full.isBlank()) return@mapNotNull null
                GiteeRepoSummary(
                    fullName = full,
                    description = o.optString("description"),
                    pushedAt = o.optString("pushed_at").takeIf { it.isNotBlank() },
                )
            }
            Pair(list, list.size >= 50)
        }.getOrNull()
    }
}
