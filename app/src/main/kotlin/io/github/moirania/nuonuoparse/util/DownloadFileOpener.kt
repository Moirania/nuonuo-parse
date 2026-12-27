/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.yunx.app.data.db.DownloadTaskEntity
import java.io.File

/**
 * 下载完成后直接在软件内查看或一键跳转到对应应用打开的工具类。
 * 支持 MediaStore content:// uri、savePath 绝对路径和旧版外部目录路径。
 */
object DownloadFileOpener {

    fun primaryPath(savePath: String): String =
        savePath.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() }.orEmpty()

    fun mimeOf(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!guessed.isNullOrBlank()) return guessed
        return when (ext) {
            "mp4", "mkv", "mov", "webm", "flv", "avi" -> "video/*"
            "mp3", "m4a", "flac", "wav", "aac", "ogg" -> "audio/*"
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> "image/*"
            "apk" -> "application/vnd.android.package-archive"
            "zip", "7z", "rar" -> "application/zip"
            "pdf" -> "application/pdf"
            "txt", "md", "log", "json" -> "text/plain"
            else -> "*/*"
        }
    }

    fun isImage(fileName: String): Boolean = mimeOf(fileName).startsWith("image/")

    /** 把 savePath 解析成可授权给其他 App 读取的 Uri（优先 content://，文件路径走 FileProvider）。 */
    fun toContentUri(context: Context, savePath: String, fileName: String = ""): Uri? {
        val path = primaryPath(savePath)
        if (path.startsWith("content://")) return Uri.parse(path)
        if (path.startsWith("file://")) {
            val f = File(Uri.parse(path).path.orEmpty())
            if (f.exists()) return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        }
        if (path.startsWith("/")) {
            val f = File(path)
            if (f.exists()) {
                runCatching {
                    return FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        f,
                    )
                }
                return Uri.fromFile(f)
            }
        }
        // 兜底：去 MediaStore Download 表里按文件名找一条最新的记录
        return findInMediaStore(context, fileName)
    }

    private fun findInMediaStore(context: Context, fileName: String): Uri? {
        if (fileName.isBlank()) return null
        return runCatching {
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            context.contentResolver.query(collection, projection, selection, arrayOf(fileName), "${MediaStore.MediaColumns.DATE_ADDED} DESC")
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        ContentUris.withAppendedId(collection, id)
                    } else null
                }
        }.getOrNull()
    }

    /**
     * 调起系统对应应用打开文件（视频→播放器，音频→音乐播放器，APK→安装器，压缩包→解压工具等）。
     * 返回 null 表示成功发起跳转；非 null 是失败原因说明。
     */
    fun openWithExternalApp(context: Context, task: DownloadTaskEntity): String? {
        val uri = toContentUri(context, task.savePath, task.fileName)
            ?: return "找不到文件位置（可能已被移动或删除）。保存目录：/storage/emulated/0/Download/糯糯/"
        val mime = mimeOf(task.fileName)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            clipData = android.content.ClipData.newRawUri("file", uri)
        }
        return try {
            context.startActivity(intent)
            null
        } catch (_: ActivityNotFoundException) {
            try {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "选择打开方式",
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                null
            } catch (e: Exception) {
                "没有找到能打开这个文件的应用（${task.fileName}）。可以点「所在目录」去文件夹里处理。"
            }
        } catch (e: SecurityException) {
            "系统拒绝授权读取该文件，可点「所在目录」在文件管理器里打开。"
        } catch (e: Exception) {
            "打开失败：${e.message ?: "未知错误"}"
        }
    }

    /** 跳转到系统文件管理器的「下载/糯糯」目录。 */
    fun openContainingFolder(context: Context, task: DownloadTaskEntity): String? {
        val docUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:Download/糯糯",
        )
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, "vnd.android.document/directory")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            Intent(Intent.ACTION_VIEW).apply {
                data = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Download/糯糯")
            },
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.fromFile(File("/storage/emulated/0/Download/糯糯")), "resource/folder")
            },
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return null
            } catch (_: Exception) {
                // 尝试下一个兜底方式
            }
        }
        return "当前系统文件管理器不支持直接跳转目录，请手动打开「下载 / 糯糯」文件夹。"
    }

    /** 读取本地图片用于软件内直接查看（限制最长边避免超大图 OOM）。 */
    suspend fun decodeImageBitmap(context: Context, task: DownloadTaskEntity, maxSide: Int = 2200): Bitmap? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val uri = toContentUri(context, task.savePath, task.fileName) ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
        }
}
