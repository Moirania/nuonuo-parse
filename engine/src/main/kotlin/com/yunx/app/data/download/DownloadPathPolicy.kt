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

package com.yunx.app.data.download

import java.io.File

/** Pure path validation shared by Android storage backends and unit tests. */
internal object DownloadPathPolicy {

    data class SafePath(val fileName: String, val relativeDirectory: String)

    fun sanitize(relativePath: String, fallbackName: String): SafePath? {
        val normalized = relativePath.replace('\\', '/')
        if (normalized.startsWith('/')) return null

        val rawParts = normalized.split('/')
        // 按 trim 后判断：sanitizeName 会 trim 每一段，" .. " 净化后就是 ".."
        if (rawParts.any { it.trim() == "." || it.trim() == ".." }) return null

        val parts = rawParts.filter { it.isNotBlank() }
        // ★ 以 '/' 结尾 = 只给了目录、没给文件名（批量下载拼出 "文件夹A/" 就是这种形态）。
        //   此时最后一段是**目录名**，不能当文件名用：否则文件会平铺到下载目录根、还顶着文件夹的名字，
        //   表现为「整个文件夹下载后只有一个文件进了文件夹，其余散落在下载目录」。
        //   名字用 fallback，目录照旧保留。
        val nameMissing = normalized.endsWith('/')
        val rawName = if (nameMissing) "" else parts.lastOrNull().orEmpty()
        val safeName = sanitizeName(rawName).ifBlank { fallbackName }
        val dirParts = if (nameMissing) parts else parts.dropLast(1)
        val safeDirectory = dirParts.joinToString("/") { sanitizeName(it) }
        return SafePath(safeName, safeDirectory)
    }

    fun isContained(base: File, candidate: File): Boolean {
        val basePath = base.canonicalFile.path.trimEnd(File.separatorChar)
        val candidatePath = candidate.canonicalFile.path
        return candidatePath != basePath && candidatePath.startsWith(basePath + File.separator)
    }

    private val bracketTopicRegex = Regex("""[#＃][^\[\]]{1,40}\[话题\][#＃]""")
    private val hashtagTokenRegex = Regex("""(^|[\s,，。!！?？~～、·|_])((?:[#＃][^\s#＃]+)+)""")
    private val leftoverHashRegex = Regex("""[#＃]+""")
    private val multiSpaceRegex = Regex("""[ \t]{2,}""")

    /** 去掉文件名里的 #话题标签（含小红书 [话题] 与全角＃），保护 C# 等写法并压掉多余空格。 */
    fun stripHashtags(text: String): String {
        return text.replace("\r\n", "\n").split('\n')
            .map { raw ->
                var s = bracketTopicRegex.replace(raw, " ")
                s = hashtagTokenRegex.replace(s) { m -> "${m.groupValues[1]} " }
                s = leftoverHashRegex.replace(s, " ")
                multiSpaceRegex.replace(s, " ").trim(' ', '\t')
            }
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    fun sanitizeName(name: String): String {
        // 先拆扩展名，避免末尾「#标签.mp4」把扩展名一起吃进标签里删掉
        val dotIdx = name.lastIndexOf('.')
        val hasExt = dotIdx > 0 && name.length - dotIdx in 2..9
        val ext = if (hasExt) name.substring(dotIdx) else ""
        val stem = if (hasExt) name.substring(0, dotIdx) else name
        val cleanStem = stripHashtags(stem).take(64).trimEnd(' ', '.', '~')
        var cleaned = (cleanStem.ifBlank { stem.replace("#", "").trim().take(40) } + ext)
            .replace(Regex("[\\\\/:*?\"<>|\u0000-\u001f]"), "_")
            .trim()
        if (cleaned.length > 120) {
            val ext = cleaned.substringAfterLast('.', "").take(10)
            val base = cleaned.substringBeforeLast('.').take(100)
            cleaned = if (ext.isNotBlank() && ext != cleaned) "$base.$ext" else cleaned.take(120)
        }
        return cleaned
    }
}
