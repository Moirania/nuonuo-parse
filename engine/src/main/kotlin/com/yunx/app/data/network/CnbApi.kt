/*
 * 糯糯（NuoNuo）扩展：CNB（cnb.cool）匿名公开数据接口
 * SPDX-License-Identifier: AGPL-3.0-or-later
 *
 * 注意：api.cnb.cool 的全局中间件要求登录（401）；公开仓库的网页域名端点
 * https://cnb.cool/<repo>/-/git/... 配合 Accept: application/json 可匿名返回 JSON。
 */
package com.yunx.app.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class CnbEntry(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val size: Long,
)

data class CnbReleaseAsset(
    val name: String,
    val size: Long,
    val downloadUrl: String,
    val updatedAt: String?,
)

data class CnbRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val publishedAt: String?,
    val assets: List<CnbReleaseAsset>,
)

data class CnbRepoSummary(
    val path: String,
    val name: String,
    val description: String,
    val updatedAt: String?,
)

class CnbApi(
    private val clientProvider: () -> OkHttpClient = { HttpClients.apiClient() },
    private val tokenProvider: () -> String? = { null },
) {
    private val client get() = clientProvider()

    private data class CacheItem(val body: String, val at: Long)
    private val cache = ConcurrentHashMap<String, CacheItem>()
    private val cacheTtlMs = 60_000L

    fun clearCache() {
        cache.clear()
    }

    companion object {
        const val WEB_BASE = "https://cnb.cool"

        fun encodeSegment(s: String): String =
            URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun encodePath(path: String): String =
            path.split('/').filter { it.isNotBlank() }.joinToString("/") { encodeSegment(it) }

        fun rawUrl(repoPath: String, ref: String, filePath: String): String =
            "$WEB_BASE/${encodePath(repoPath)}/-/git/raw/${encodeSegment(ref)}/${encodePath(filePath)}"

        fun archiveZipUrl(repoPath: String, ref: String): String =
            "$WEB_BASE/${encodePath(repoPath)}/-/git/archive/${encodeSegment(ref)}.zip"

        fun releaseDownloadUrl(repoPath: String, tag: String, fileName: String): String =
            "$WEB_BASE/${encodePath(repoPath)}/-/releases/download/${encodeSegment(tag)}/${encodePath(fileName)}"
    }

    private suspend fun getJsonBody(url: String, allowCache: Boolean = true): String? = withContext(Dispatchers.IO) {
        if (allowCache) {
            cache[url]?.let { if (System.currentTimeMillis() - it.at < cacheTtlMs) return@withContext it.body }
        }
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "NuoNuo-Android")
            .apply {
                tokenProvider()?.trim()?.takeIf { it.isNotBlank() }?.let {
                    header("Authorization", "Bearer ${PlatformTokenStore.normalizeToken(it)}")
                }
            }
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val text = resp.body?.string() ?: return@withContext null
            val trimmed = text.trimStart()
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return@withContext null
            if (allowCache) cache[url] = CacheItem(text, System.currentTimeMillis())
            text
        }
    }

    suspend fun getDefaultBranch(repoPath: String): String? {
        val body = getJsonBody("$WEB_BASE/${encodePath(repoPath)}/-/git/head") ?: return null
        return runCatching { JSONObject(body).optString("name").takeIf { it.isNotBlank() } }.getOrNull()
    }

    /** 列出指定目录单层内容；文件大小缺失时并发 HEAD raw 地址补齐（最多限流 6 并发）。 */
    suspend fun listDir(repoPath: String, ref: String, dirPath: String, fetchSizes: Boolean = true): List<CnbEntry>? {
        val base = "$WEB_BASE/${encodePath(repoPath)}/-/git/contents"
        val url = buildString {
            append(base)
            if (dirPath.isNotBlank()) append('/').append(encodePath(dirPath))
            append("?ref=").append(encodeSegment(ref))
        }
        val body = getJsonBody(url) ?: return null
        val entries = runCatching {
            val arr = JSONObject(body).optJSONArray("entries") ?: return@runCatching emptyList<CnbEntry>()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val type = o.optString("type")
                    val isDir = type == "tree" || type == "dir"
                    val path = o.optString("path").ifBlank { dirPath.trimEnd('/') + "/" + o.optString("name") }
                    val name = o.optString("name").ifBlank { path.substringAfterLast('/') }
                    var size = if (o.has("size") && !o.isNull("size")) o.optLong("size", -1L) else -1L
                    if (size < 0) size = o.optString("size").toLongOrNull() ?: -1L
                    add(CnbEntry(path = path, name = name, isDir = isDir, size = size))
                }
            }
        }.getOrNull() ?: return null

        val sorted = entries.sortedWith(compareByDescending<CnbEntry> { it.isDir }.thenBy { it.name.lowercase() })
        val missing = sorted.filter { !it.isDir && it.size < 0 }
        if (!fetchSizes || missing.isEmpty()) return sorted

        val sizes = coroutineScope {
            val sem = Semaphore(6)
            missing.associate { entry ->
                val asyncJob = async(Dispatchers.IO) {
                    sem.withPermit { headContentLength(rawUrl(repoPath, ref, entry.path)) }
                }
                entry.path to asyncJob
            }.mapValues { (_, job) -> job.await() }
        }
        return sorted.map { if (!it.isDir && it.size < 0) it.copy(size = sizes[it.path] ?: -1L) else it }
    }

    private fun headContentLength(url: String): Long = runCatching {
        val req = Request.Builder().url(url).head().build()
        client.newBuilder().callTimeout(5, TimeUnit.SECONDS).build()
            .newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) -1L else resp.header("Content-Length")?.toLongOrNull() ?: -1L
            }
    }.getOrDefault(-1L)

    suspend fun getReadme(repoPath: String, ref: String): String? = withContext(Dispatchers.IO) {
        val candidates = listOf("README.md", "README.zh-CN.md", "README.zh.md", "readme.md", "README.MD")
        for (name in candidates) {
            val text = fetchReadmeText(rawUrl(repoPath, ref, name))
            if (!text.isNullOrBlank()) return@withContext text
        }
        null
    }

    private fun fetchReadmeText(url: String): String? {
        return try {
            val req = Request.Builder().url(url).header("User-Agent", "NuoNuo-Android").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val contentType = resp.header("Content-Type").orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) return null
                val body = resp.body ?: return null
                if (body.contentLength() > 2 * 1024 * 1024) return null
                body.string().takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getReleases(repoPath: String, page: Int = 1, pageSize: Int = 50): List<CnbRelease>? {
        val url = "$WEB_BASE/${encodePath(repoPath)}/-/releases?page=$page&page_size=$pageSize"
        val body = getJsonBody(url) ?: return null
        return runCatching {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optBoolean("draft", false)) continue
                    val tag = o.optString("tag_name").ifBlank { continue }
                    val assetsArr = o.optJSONArray("assets")
                    val assets = mutableListOf<CnbReleaseAsset>()
                    if (assetsArr != null) {
                        for (j in 0 until assetsArr.length()) {
                            val a = assetsArr.optJSONObject(j) ?: continue
                            val name = a.optString("name").ifBlank { a.optString("path").substringAfterLast('/') }
                            if (name.isBlank()) continue
                            var size = if (a.has("size") && !a.isNull("size")) a.optLong("size", -1L) else -1L
                            if (size < 0) size = a.optString("size").toLongOrNull() ?: -1L
                            val browserUrl = a.optString("browser_download_url")
                            val downloadUrl = when {
                                browserUrl.startsWith("http") -> browserUrl
                                else -> releaseDownloadUrl(repoPath, tag, name)
                            }
                            assets.add(CnbReleaseAsset(name, size, downloadUrl, a.optString("updated_at").ifBlank { null }))
                        }
                    }
                    add(
                        CnbRelease(
                            tagName = tag,
                            name = o.optString("name").ifBlank { tag },
                            body = o.optString("body"),
                            draft = o.optBoolean("draft", false),
                            prerelease = o.optBoolean("prerelease", false),
                            publishedAt = o.optString("published_at").ifBlank { o.optString("created_at").ifBlank { null } },
                            assets = assets,
                        )
                    )
                }
            }
        }.getOrNull()
    }

    suspend fun getGroupRepos(slug: String, page: Int = 1, pageSize: Int = 50): List<CnbRepoSummary>? {
        val url = "$WEB_BASE/${encodePath(slug)}/-/repos?page=$page&page_size=$pageSize"
        val body = getJsonBody(url) ?: return null
        return runCatching {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val path = o.optString("path").ifBlank { o.optString("web_url").removePrefix("$WEB_BASE/") }
                    if (path.isBlank()) continue
                    val name = o.optString("name").ifBlank { path.substringAfterLast('/') }
                    val updated = o.optString("updated_at").ifBlank { o.optString("last_updated_at").ifBlank { null } }
                    add(CnbRepoSummary(path = path, name = name, description = o.optString("description"), updatedAt = updated))
                }
            }
        }.getOrNull()
    }
}
