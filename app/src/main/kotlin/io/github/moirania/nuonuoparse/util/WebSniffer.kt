/*
 * 糯糯（NuoNuo）- 网页视频资源嗅探（源码直取 + WebView 请求拦截辅助）
 * 参考 link-downloader 的网页资源嗅探思路实现，纯公开网络请求分析，不破解 DRM。
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

object WebSniffer {

    const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

    private val mediaRegex = Regex(
        """https?://[^\s"'<>\\]{8,1500}?\.(?:mp4|m3u8|mpd|flv)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val keyUrlRegex = Regex(
        """["'](?:playUrl|play_url|videoUrl|video_url|src|contentUrl|hlsUrl)["']\s*:\s*["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val tagSrcRegex = Regex(
        """<(?:video|source)\b[^>]*\bsrc\s*=\s*["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val blockedHosts = listOf(
        "doubleclick.net", "googlesyndication.com", "google-analytics.com", "googletagmanager.com",
        "adservice.google", "ads.yahoo.com", "adsystem", "adcolony", "applovin", "unityads",
        "umeng.com", "analytics", "sentry.io", "clarity.ms", "hotjar.com",
    )

    fun looksLikeMediaUrl(url: String): Boolean {
        val u = unescape(url)
        if (!u.startsWith("http://") && !u.startsWith("https://")) return false
        val host = runCatching { URI(u).host.orEmpty().lowercase() }.getOrDefault("")
        if (host.isBlank() || blockedHosts.any { host.contains(it) }) return false
        val path = runCatching { URI(u).path.orEmpty().lowercase() }.getOrDefault("")
        val query = u.substringAfter('?', "")
        return path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".mpd") ||
            path.endsWith(".flv") || path.endsWith(".mov") || path.endsWith(".webm") ||
            query.contains("mime_type=video") || query.contains("mime=video") ||
            query.contains("format=mp4") || path.contains("/videoplayback")
    }

    fun normalizeAndDedup(urls: Collection<String>, pageUrl: String): List<String> {
        val baseUri = runCatching { URI(pageUrl) }.getOrNull()
        val clean = LinkedHashSet<String>()
        for (raw in urls) {
            var u = unescape(raw).trim().trimEnd('.', ',', ';', ')')
            if (u.isBlank() || u.startsWith("blob:") || u.startsWith("data:")) continue
            if (u.startsWith("//")) u = "https:$u"
            if (!u.startsWith("http")) {
                u = runCatching { baseUri?.resolve(u)?.toString() ?: "" }.getOrDefault("")
            }
            if (looksLikeMediaUrl(u)) clean.add(u)
        }
        return clean.sortedWith(
            compareBy< String > {
                val p = it.substringBefore('?').lowercase()
                when {
                    p.endsWith(".m3u8") -> 0
                    p.endsWith(".mpd") -> 2
                    p.endsWith(".mp4") || p.endsWith(".mov") -> 0
                    else -> 1
                }
            }
        ).take(40)
    }

    fun unescape(raw: String): String {
        var s = raw.replace("\\/", "/")
            .replace("\\u002F", "/").replace("\\u002f", "/")
            .replace("\\u003A", ":").replace("\\u003a", ":")
            .replace("&amp;", "&")
        return s
    }

    fun extractFromHtml(html: String, pageUrl: String): List<String> {
        val candidates = ArrayList<String>()
        for (m in mediaRegex.findAll(html)) candidates.add(m.value)
        for (m in keyUrlRegex.findAll(html)) candidates.add(m.groupValues[1])
        for (m in tagSrcRegex.findAll(html)) candidates.add(m.groupValues[1])
        return normalizeAndDedup(candidates, pageUrl)
    }

    suspend fun sniffHtmlOnce(pageUrl: String): List<String> = withContext(Dispatchers.IO) {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
        val req = Request.Builder().url(pageUrl)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            .get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("网页请求失败：HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("网页内容为空")
            val html = body.string()
            extractFromHtml(html.take(4_000_000), resp.request.url.toString())
        }
    }
}
