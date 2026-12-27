/*
 * 糯糯（NuoNuo）- 解析内核（yt-dlp）在线更新
 * 参考 link-downloader 的 PyPI wheel 下载 + SHA-256 校验 + 回退机制。
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

object KernelUpdater {

    const val BUILT_IN_VERSION = "2026.12.12"
    private const val SECRET_PREFS = "nuonuo_private_prefs"
    private const val KEY_ACTIVE_VERSION = "ytdlp_online_version"

    data class KernelRelease(
        val version: String,
        val wheelUrl: String,
        val sha256: String,
        val size: Long,
    )

    private fun client() = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun coreDir(context: Context): File = File(context.filesDir, "yt_dlp_core")

    fun activeVersion(context: Context): String =
        context.getSharedPreferences(SECRET_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_VERSION, "") ?: ""

    /** 供 Python 桥接传入的在线内核目录；若文件不完整返回空串，自动使用内置版。 */
    fun activeCoreDirOrEmpty(context: Context): String {
        val dir = coreDir(context)
        if (activeVersion(context).isNotBlank() &&
            File(dir, "yt_dlp/__init__.py").isFile &&
            File(dir, "yt_dlp/version.py").isFile
        ) {
            return dir.absolutePath
        }
        return ""
    }

    suspend fun checkLatest(): KernelRelease = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("https://pypi.org/pypi/yt-dlp/json").get().build()
        client().newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("PyPI 请求失败：HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw IllegalStateException("PyPI 返回为空")
            val json = JSONObject(body)
            val version = json.getJSONObject("info").getString("version")
            val urls = json.getJSONArray("urls")
            var wheelUrl = ""
            var sha256 = ""
            var size = 0L
            for (i in 0 until urls.length()) {
                val item = urls.getJSONObject(i)
                val name = item.optString("filename")
                if (item.optString("packagetype") == "bdist_wheel" &&
                    name.endsWith("py3-none-any.whl")
                ) {
                    wheelUrl = item.getString("url")
                    sha256 = item.getJSONObject("digests").optString("sha256", "")
                    size = item.optLong("size", 0L)
                    break
                }
            }
            if (wheelUrl.isBlank()) throw IllegalStateException("PyPI 上没有找到通用 wheel 包")
            if (sha256.isBlank()) throw IllegalStateException("PyPI 未提供 SHA-256 摘要，出于安全拒绝安装")
            KernelRelease(version, wheelUrl, sha256, size)
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        release: KernelRelease,
        onProgress: (Float) -> Unit = {},
    ): Unit = withContext(Dispatchers.IO) {
        val cacheDir = File(context.cacheDir, "kernel_update").apply { mkdirs() }
        val tmpWheel = File(cacheDir, "yt-dlp-${release.version}.whl.part")
        val doneWheel = File(cacheDir, "yt-dlp-${release.version}.whl")
        if (doneWheel.exists()) doneWheel.delete()

        try {
            val req = Request.Builder().url(release.wheelUrl)
                .header("User-Agent", "NuoNuo-KernelUpdater").get().build()
            client().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("下载内核失败：HTTP ${resp.code}")
                val body = resp.body ?: throw IllegalStateException("下载内容为空")
                val total = if (body.contentLength() > 0) body.contentLength() else release.size
                body.byteStream().use { input ->
                    FileOutputStream(tmpWheel).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        var copied = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            copied += read
                            if (total > 0) onProgress((copied.toFloat() / total).coerceIn(0f, 0.99f))
                        }
                    }
                }
            }
            if (sha256Of(tmpWheel) != release.sha256.lowercase()) {
                throw IllegalStateException("SHA-256 校验不通过，已拒绝安装该内核包")
            }

            val stage = File(context.filesDir, "yt_dlp_core_new")
            stage.deleteRecursively()
            stage.mkdirs()
            extractWheel(tmpWheel, stage)
            require(File(stage, "yt_dlp/version.py").isFile) { "内核包缺少 yt_dlp/version.py，文件结构异常" }

            val target = coreDir(context)
            val backup = File(context.filesDir, "yt_dlp_core_bak")
            backup.deleteRecursively()
            val hadOld = target.exists()
            if (hadOld) {
                if (!target.renameTo(backup)) throw IllegalStateException("备份旧内核失败，未做任何改动")
            }
            try {
                if (!stage.renameTo(target)) throw IllegalStateException("启用新内核失败")
            } catch (e: Exception) {
                if (hadOld) backup.renameTo(target)
                throw e
            }
            backup.deleteRecursively()
            context.getSharedPreferences(SECRET_PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_ACTIVE_VERSION, release.version).apply()
            onProgress(1f)
        } finally {
            tmpWheel.delete()
            doneWheel.delete()
        }
    }

    fun restoreBuiltIn(context: Context) {
        coreDir(context).deleteRecursively()
        File(context.filesDir, "yt_dlp_core_new").deleteRecursively()
        context.getSharedPreferences(SECRET_PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_ACTIVE_VERSION).apply()
    }

    internal fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            var n: Int
            while (input.read(buf).also { n = it } != -1) digest.update(buf, 0, n)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun extractWheel(wheel: File, destDir: File) {
        val destCanonical = destDir.canonicalPath + File.separator
        ZipInputStream(wheel.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && (name.startsWith("yt_dlp/"))) {
                    val outFile = File(destDir, name)
                    val outCanonical = outFile.canonicalPath
                    require(outCanonical.startsWith(destCanonical)) { "非法压缩包路径：$name" }
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out -> zis.copyTo(out) }
                } else if (!entry.isDirectory && name.contains(".dist-info/") && name.startsWith("yt_dlp")) {
                    val outFile = File(destDir, name)
                    val outCanonical = outFile.canonicalPath
                    require(outCanonical.startsWith(destCanonical)) { "非法压缩包路径：$name" }
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out -> zis.copyTo(out) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
