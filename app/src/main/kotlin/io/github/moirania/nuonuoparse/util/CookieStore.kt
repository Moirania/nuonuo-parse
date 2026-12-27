/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * 通用解析（yt-dlp）的网站 Cookie 存储。
 * 只保存在应用私有目录 / 私有 SharedPreferences，不会上传或同步到系统备份之外的地方。
 * - Netscape `cookies.txt`：传给 yt-dlp 的 `cookiefile`，适合 YouTube、X、TikTok 等；
 * - Cookie 请求头字符串：作为 `Cookie` 请求头发送，适合直接粘贴单站 Cookie。
 */
object CookieStore {

    private const val SECRET_PREFS = "nuonuo_private_prefs"
    private const val KEY_HEADER = "yt_cookie_header"

    fun cookieFile(context: Context): File =
        File(context.filesDir, "yt_cookies/cookies.txt")

    fun activeCookieFilePath(context: Context): String {
        val f = cookieFile(context)
        return if (f.isFile && f.length() > 0L) f.absolutePath else ""
    }

    fun header(context: Context): String =
        context.getSharedPreferences(SECRET_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_HEADER, "") ?: ""

    fun saveHeader(context: Context, header: String) {
        context.getSharedPreferences(SECRET_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_HEADER, header.trim()).apply()
    }

    /** 保存 Netscape 格式的 cookies.txt 文本，返回有效 cookie 条数；格式不对抛异常。 */
    fun saveCookiesTxtText(context: Context, text: String): Int {
        val normalized = text.replace("\r\n", "\n").replace("\u0000", "")
        require(normalized.length <= 8 * 1024 * 1024) { "Cookie 文件过大（超过 8 MB）" }
        var count = 0
        val cleanLines = ArrayList<String>()
        cleanLines.add("# Netscape HTTP Cookie File")
        for (rawLine in normalized.lines()) {
            val line = rawLine.trimEnd()
            if (line.isBlank()) continue
            if (line.startsWith("#") && !line.startsWith("#HttpOnly_")) {
                continue
            }
            val cols = line.split("\t")
            if (cols.size >= 7 && cols[0].isNotBlank() && cols[5].isNotBlank()) {
                count++
                cleanLines.add(cols.take(7).joinToString("\t"))
            }
        }
        require(count > 0) { "没有识别到有效的 cookies.txt 内容（应为 7 列制表符分隔的 Netscape 格式）" }
        val file = cookieFile(context)
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "cookies.txt.tmp")
        tmp.writeText(cleanLines.joinToString("\n") + "\n", Charsets.UTF_8)
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(), Charsets.UTF_8)
            tmp.delete()
        }
        file.setReadable(true, true)
        return count
    }

    fun importFromUri(context: Context, uri: Uri): Int {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            String(bytes, Charsets.UTF_8)
        } ?: throw IllegalStateException("无法读取所选文件")
        return saveCookiesTxtText(context, text)
    }

    fun countFileCookies(context: Context): Int {
        val file = cookieFile(context)
        if (!file.isFile) return 0
        return file.readLines().count { it.isNotBlank() && (!it.startsWith("#") || it.startsWith("#HttpOnly_")) }
    }

    fun clear(context: Context) {
        runCatching { cookieFile(context).delete() }
        saveHeader(context, "")
    }

    /** 格式转换：把粘贴的 Cookie 请求头追加写入 Netscape 文件（按用户填写的域名）。 */
    fun appendHeaderAsNetscape(context: Context, header: String, domain: String): Int {
        val cleanDomain = domain.trim().removePrefix("https://").removePrefix("http://").substringBefore('/')
        require(cleanDomain.isNotEmpty() && cleanDomain.contains('.')) { "请填写正确的网站域名，例如 example.com" }
        val cleanHeader = header.trim().removePrefix("Cookie:").trim()
        require(cleanHeader.contains('=')) { "Cookie 格式不正确，应类似 key=value; key2=value2" }
        val domainField = if (cleanDomain.startsWith('.')) cleanDomain else ".$cleanDomain"
        val newLines = cleanHeader.split(';').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val k = pair.substring(0, idx).trim()
            val v = pair.substring(idx + 1).trim()
            "$domainField\tTRUE\t/\tTRUE\t0\t$k\t$v"
        }
        require(newLines.isNotEmpty()) { "没有可写入的 Cookie 项" }
        val newKeys = newLines.map { it.substringAfterLast('\t') to cleanDomain.removePrefix(".") }.toSet()
        val existing = runCatching {
            cookieFile(context).readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        }.getOrDefault(emptyList()).filterNot { old ->
            val cols = old.split('\t')
            if (cols.size < 7) false else {
                val oldDomain = cols[0].removePrefix(".").removePrefix("#HttpOnly_")
                newKeys.any { (key, d) -> key == cols[5] && (oldDomain == d || oldDomain.endsWith(".$d")) }
            }
        }
        val all = listOf("# Netscape HTTP Cookie File") + existing + newLines
        return saveCookiesTxtText(context, all.joinToString("\n"))
    }
}
