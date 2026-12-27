/*
 * 糯糯（NuoNuo）- 字幕与封面直存工具
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.yunx.app.data.download.DownloadManagerHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object SubtitleCoverSaver {

    private fun client() = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 下载字幕并转成 SRT，保存到公共 Download/糯糯/字幕/ 目录。
     * Android 10+ 走 MediaStore（无需存储权限）；更低版本通过内置下载器下载原始字幕文件。
     */
    suspend fun saveSubtitleSrt(
        context: Context,
        subtitleUrl: String,
        ext: String,
        headers: Map<String, String>,
        baseName: String,
        lang: String,
    ): String = withContext(Dispatchers.IO) {
        val cleanTitle = baseName.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_").trim().take(60).ifBlank { "video" }
        val cleanLang = lang.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "sub" }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val fileExt = if (ext.equals("srt", true)) ".srt" else ".vtt"
            DownloadManagerHolder.get(context).enqueue(
                url = subtitleUrl,
                fileName = "${cleanTitle}.${cleanLang}$fileExt",
                headers = headers,
                size = -1L,
                platform = "subtitle",
            )
            return@withContext "已加入下载列表（字幕文件）"
        }

        val req = Request.Builder().url(subtitleUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/130.0.0.0 Mobile Safari/537.36")
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .get().build()
        val bodyText = client().newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("字幕下载失败：HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("字幕内容为空")
        }
        val srt = if (ext.equals("vtt", true) || bodyText.trimStart().startsWith("WEBVTT")) {
            SubtitleFormatter.webVttToSrt(bodyText)
        } else {
            bodyText
        }

        val name = "${cleanTitle}.${cleanLang}.srt"
        val relDir = Environment.DIRECTORY_DOWNLOADS + "/糯糯/字幕/"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/x-subrip")
            put(MediaStore.Downloads.RELATIVE_PATH, relDir)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IllegalStateException("无法创建字幕文件")
        try {
            resolver.openOutputStream(uri)?.use { it.write(srt.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("写入字幕失败")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "已保存到 Download/糯糯/字幕/$name"
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    /** 下载封面图片并保存到公共 Download/糯糯/ 目录。 */
    suspend fun saveCoverImage(
        context: Context,
        imageUrl: String,
        baseName: String,
    ): String = withContext(Dispatchers.IO) {
        val cleanTitle = baseName.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_").trim().take(60).ifBlank { "cover" }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            DownloadManagerHolder.get(context).enqueue(
                url = imageUrl,
                fileName = "${cleanTitle}_封面.jpg",
                size = -1L,
                platform = "cover",
            )
            return@withContext "已加入下载列表（封面图片）"
        }
        val req = Request.Builder().url(imageUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/130.0.0.0 Mobile Safari/537.36")
            .get().build()
        val bytes = client().newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("封面下载失败：HTTP ${resp.code}")
            resp.body?.bytes() ?: throw IllegalStateException("封面内容为空")
        }
        val name = "${cleanTitle}_封面.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/糯糯")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IllegalStateException("无法创建封面文件")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IllegalStateException("写入封面失败")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "封面已保存到 Download/糯糯/$name"
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }
}
