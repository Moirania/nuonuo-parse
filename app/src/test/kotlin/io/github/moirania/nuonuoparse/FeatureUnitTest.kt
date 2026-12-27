/*
 * 糯糯（NuoNuo）- v1.1.1 新增功能纯逻辑与工具单元测试
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import io.github.moirania.nuonuoparse.ui.parse.YtDlpFormat
import io.github.moirania.nuonuoparse.util.CaptionCleaner
import io.github.moirania.nuonuoparse.util.CookieStore
import io.github.moirania.nuonuoparse.util.DirectLinkHelper
import io.github.moirania.nuonuoparse.util.SubtitleFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NuonuoApp::class)
class FeatureUnitTest {

    @Test
    fun captionCleanerRemovesBasicHashtags() {
        val r = CaptionCleaner.stripHashtags("今天真好看 #视频标签 #日常")
        assertEquals("今天真好看", r.text)
        assertEquals(2, r.removedTags)
    }

    @Test
    fun captionCleanerSupportsXiaohongshuAndFullWidthHash() {
        val r = CaptionCleaner.stripHashtags("穿搭分享#ootd[话题]# #显瘦\n＃今日穿搭")
        assertEquals("穿搭分享", r.text)
        assertEquals(3, r.removedTags)
    }

    @Test
    fun captionCleanerPreservesLineBreaksAndProtectsCSharp() {
        val r = CaptionCleaner.stripHashtags("C# 编程笔记 #代码\n\n第二段 #学习")
        assertEquals("C# 编程笔记\n\n第二段", r.text)
        assertEquals(2, r.removedTags)
    }

    @Test
    fun captionCleanerDropsTagOnlyLinesWithoutExtraBlankGap() {
        val r = CaptionCleaner.stripHashtags("第一行正文\n#视频标签 #日常\n第二行正文")
        assertEquals("第一行正文\n第二行正文", r.text)
        assertEquals(2, r.removedTags)
    }

    @Test
    fun cleanVideoCaptionDoesNotDuplicateTitle() {
        val r = CaptionCleaner.cleanVideoCaption("标题", "标题 #视频标签\n第二行")
        assertEquals("标题\n第二行", r.text)
        assertEquals(1, r.removedTags)

        val onlyTitle = CaptionCleaner.cleanVideoCaption("只有标题 #tag", "")
        assertEquals("只有标题", onlyTitle.text)
        assertEquals(1, onlyTitle.removedTags)
    }

    @Test
    fun subtitleFormatterConvertsWebVttToSrt() {
        val vtt = "WEBVTT\nKind: captions\nLanguage: zh\n\n00:01.000 --> 00:03.500 align:start\n<c>你好</c>\n\n00:00:04.000 --> 00:00:06.250\n世界\n"
        val srt = SubtitleFormatter.webVttToSrt(vtt)
        assertTrue(srt.contains("1\n00:00:01,000 --> 00:00:03,500\n你好"))
        assertTrue(srt.contains("2\n00:00:04,000 --> 00:00:06,250\n世界"))
        assertFalse(srt.contains("<c>"))
        assertFalse(srt.contains("WEBVTT"))
    }

    @Test
    fun directLinkHelperExtractsAndDeduplicatesUrls() {
        val text = "看这个 https://a.com/1.mp4，还有 https://b.com/2.mp4。重复 https://a.com/1.mp4"
        val urls = DirectLinkHelper.extractUrls(text)
        assertEquals(listOf("https://a.com/1.mp4", "https://b.com/2.mp4"), urls)
    }

    @Test
    fun directLinkHelperSortsFormatsByPreferredHeight() {
        fun fmt(h: Int) = YtDlpFormat(
            url = "https://example.com/$h.mp4",
            ext = "mp4",
            height = h,
            width = h * 16 / 9,
            fps = 30.0,
            filesize = 1000L,
            formatNote = "",
            formatId = "$h",
            hasVideo = true,
            hasAudio = true,
            protocol = "https",
            vcodec = "avc1",
            httpHeaders = emptyMap(),
        )
        val list = listOf(fmt(360), fmt(1080), fmt(720), fmt(480))
        assertEquals(1080, DirectLinkHelper.sortFormatsByPreference(list, 0).first().height)
        assertEquals(720, DirectLinkHelper.sortFormatsByPreference(list, 720).first().height)
        assertEquals(480, DirectLinkHelper.sortFormatsByPreference(list, 480).first().height)
    }

    @Test
    fun qrBitmapCanBeGenerated() {
        val bmp: Bitmap? = DirectLinkHelper.createQrBitmap("https://example.com/video", size = 320)
        assertNotNull(bmp)
        assertEquals(320, bmp!!.width)
    }

    @Test
    fun cookieStoreSavesValidNetscapeTextAndRejectsGarbage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CookieStore.clear(context)
        val good = "# Netscape HTTP Cookie File\n.example.com\tTRUE\t/\tTRUE\t0\tsession\tabc123\n"
        val count = CookieStore.saveCookiesTxtText(context, good)
        assertEquals(1, count)
        assertEquals(1, CookieStore.countFileCookies(context))

        val rejected = runCatching { CookieStore.saveCookiesTxtText(context, "这不是 cookies 文件") }.isFailure
        assertTrue(rejected)
        CookieStore.clear(context)
        assertEquals(0, CookieStore.countFileCookies(context))
    }
}
