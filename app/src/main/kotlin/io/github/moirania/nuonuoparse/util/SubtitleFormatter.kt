/*
 * 糯糯（NuoNuo）- WebVTT 字幕转 SRT 工具（纯 Kotlin，可单元测试）
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

object SubtitleFormatter {

    /**
     * 把 WebVTT 文本转换为常见播放器支持的 SRT 文本。
     * 去掉 WEBVTT 头、NOTE 注释块、样式标签与行内位置属性，把 `00:00.000` / `00:00:00.000` 统一成 SRT 时间戳。
     */
    fun webVttToSrt(vtt: String): String {
        val lines = vtt.replace("\r\n", "\n").replace("\uFEFF", "").split('\n')
        // 若输入本身已是 SRT 则直接返回
        if (!lines.firstOrNull().orEmpty().trim().startsWith("WEBVTT")) {
            return vtt.trim() + "\n"
        }
        var index = 1
        val result = StringBuilder()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            when {
                line.isEmpty() || line.startsWith("WEBVTT") || line.startsWith("Kind:") || line.startsWith("Language:") -> {
                    i++
                    continue
                }
                line.startsWith("NOTE") || line.startsWith("STYLE") || line.startsWith("REGION") -> {
                    i++
                    while (i < lines.size && lines[i].isNotBlank()) i++
                    continue
                }
                line.contains("-->") -> {
                    val parts = line.split("-->")
                    val start = normalizeTimestamp(parts[0].trim())
                    val end = normalizeTimestamp(parts[1].trim().substringBefore(' '))
                    val textLines = ArrayList<String>()
                    i++
                    while (i < lines.size && lines[i].isNotBlank()) {
                        textLines.add(stripCueTags(lines[i].trim()))
                        i++
                    }
                    if (textLines.isNotEmpty()) {
                        result.append(index++).append('\n')
                        result.append(start).append(" --> ").append(end).append('\n')
                        result.append(textLines.joinToString("\n")).append("\n\n")
                    } else {
                        i++
                    }
                }
                else -> i++
            }
        }
        return result.toString().trimEnd() + "\n"
    }

    private fun normalizeTimestamp(raw: String): String {
        val cleaned = raw.replace(',', '.')
        val parts = cleaned.split(':')
        val full = if (parts.size == 2) "00:$cleaned" else cleaned
        val base = full.substringBefore('.')
        val frac = full.substringAfter('.', "000").take(3).padEnd(3, '0')
        val b = base.split(':')
        val hh = b.getOrElse(0) { "00" }.padStart(2, '0')
        val mm = b.getOrElse(1) { "00" }.padStart(2, '0')
        val ss = b.getOrElse(2) { "00" }.padStart(2, '0')
        return "$hh:$mm:$ss,$frac"
    }

    private fun stripCueTags(text: String): String =
        text.replace(Regex("""</?(?:c[^>]*|i|b|u|ruby|rt|font[^>]*)>"""), "")
}
