/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

/** 视频/图文文案清理结果。 */
data class CleanedCaption(
    val text: String,
    val removedTags: Int,
)

/**
 * 复制视频文案时自动去掉 `#视频标签`、`#搞笑` 等话题标签：
 * - 支持抖音/快手/B站常见的「文字#标签」与「#标签 #标签2」连写、空格分隔写法；
 * - 支持全角 `＃`、小红书 `#话题[话题]#` 或 `#话题#` 形式；
 * - 不误删英文单词内部的 `#`（例如 `C#`、版本号 `abc#1` 中的 `#`）；
 * - 清理掉标签后留下的多余空格与连续空行，保留正常文案的换行。
 */
object CaptionCleaner {

    /** 生成干净的展示文件名：去掉 #话题标签（保护扩展名），正文截断到 64 字并保留原扩展名。 */
    fun cleanFileName(raw: String): String {
        val name = raw.trim()
        if (name.isEmpty()) return ""
        val dotIdx = name.lastIndexOf('.')
        val hasExt = dotIdx > 0 && name.length - dotIdx in 2..9
        val ext = if (hasExt) name.substring(dotIdx) else ""
        val stem = if (hasExt) name.substring(0, dotIdx) else name
        val cleanStem = stripHashtags(stem).text
            .replace('\n', ' ')
            .replace(multiSpaceRegex, " ")
            .take(64)
            .trimEnd(' ', '.', '~')
            .replace("#", "")
            .ifBlank { stem.replace("#", "").take(40).trim() }
        return cleanStem + ext
    }

    private val pairedTopicRegex = Regex("""[#＃][^\s#＃\[\]]{0,40}\[话题\][#＃]?""")
    private val singleTagRegex = Regex("""(?<![A-Za-z0-9])[#＃][^\s#＃,，。！？!?、；;：:（）()\[\]【】「」"“”'’]{1,40}""")
    private val leftoverHashRegex = Regex("""(?<=\s)[#＃]+(?=\s|$)""")
    private val multiSpaceRegex = Regex("""[ \t]{2,}""")

    fun stripHashtags(raw: String): CleanedCaption {
        if (raw.isBlank()) return CleanedCaption("", 0)
        var removed = 0
        val normalized = raw.replace("\r\n", "\n").replace('\u00A0', ' ')
        val afterPaired = pairedTopicRegex.replace(normalized) { m ->
            removed++
            ""
        }
        val afterSingle = singleTagRegex.replace(afterPaired) { m ->
            removed++
            ""
        }
        val origLines = normalized.split('\n')
        val cleanedLines = afterSingle.split('\n')
        val outLines = ArrayList<String>()
        var lastWasBlank = false
        for (i in cleanedLines.indices) {
            val line = cleanedLines[i].replace(leftoverHashRegex, " ")
                .replace(multiSpaceRegex, " ")
                .trim()
                .trimEnd('#', '＃')
                .trim()
            if (line.isEmpty()) {
                // 原本就存在的空行保留段落间隔；整行只有话题标签、删掉后变空的行直接去掉
                val origBlank = origLines.getOrNull(i).isNullOrBlank()
                if (origBlank && outLines.isNotEmpty() && !lastWasBlank) {
                    outLines.add("")
                    lastWasBlank = true
                }
            } else {
                outLines.add(line)
                lastWasBlank = false
            }
        }
        return CleanedCaption(outLines.joinToString("\n").trim(), removed)
    }

    /**
     * 把标题与简介合并成一段文案（若简介里已经包含标题则不重复拼接），再去除话题标签。
     */
    fun cleanVideoCaption(title: String, description: String?): CleanedCaption {
        val t = title.trim()
        val d = description.orEmpty().trim()
        val raw = when {
            d.isEmpty() -> t
            t.isEmpty() -> d
            d.contains(t) -> d
            else -> "$t\n$d"
        }
        return stripHashtags(raw)
    }
}
