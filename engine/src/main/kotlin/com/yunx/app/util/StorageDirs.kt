/*
 * YunX (云析) - A network drive share-link parser and high-speed downloader for Android.
 * Copyright (C) 2026 CYQawa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.yunx.app.util

import android.os.Environment
import java.io.File

/**
 * 下载目录的公共口径（内置分片下载器与 Gopeed 引擎共用，别各自写死一份）。
 *
 * 两套下载器的落盘方式完全不同 —— 内置的走 MediaStore/SAF（写 `content://`，Android 10+ 免存储权限），
 * 引擎是原生核心、**只能按真实文件路径写** —— 但**默认目录是同一个**：
 * 公共 `Download` 根目录，也就是 `/storage/emulated/0/Download/`（用户要求「默认下载目录统一」）。
 */
object StorageDirs {

    /** 本软件在公共 Download 目录下的专属文件夹名：/storage/emulated/0/Download/糯糯 */
    const val APP_FOLDER_NAME = "糯糯"

    /** 公共 Download 根目录：/storage/emulated/0/Download */
    @Suppress("DEPRECATION")
    fun publicDownloadRoot(): File =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

    /**
     * 默认下载目录：公共 `Download/糯糯` 专属文件夹。
     *
     * 内置下载器（Android 10+ 走 MediaStore 的 `RELATIVE_PATH = Download/糯糯`；
     * Android 9- 走真实路径）与引擎（真实路径）共用同一落点。
     */
    fun defaultDownloadDir(): File = File(publicDownloadRoot(), APP_FOLDER_NAME)

    /** 默认下载目录的绝对路径（UI 展示用） */
    fun defaultDownloadPath(): String = defaultDownloadDir().absolutePath

    /** 尽力创建默认下载目录（Android 10+ 若受分区存储限制创建失败也无妨，首次保存时由 MediaStore 自动建目录） */
    fun ensureDefaultDir(): File {
        val dir = defaultDownloadDir()
        runCatching { if (!dir.exists()) dir.mkdirs() }
        return dir
    }
}
