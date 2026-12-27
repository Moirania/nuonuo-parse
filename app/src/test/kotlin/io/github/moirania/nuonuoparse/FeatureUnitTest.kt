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

    @Test
    fun cnbLinkParserRecognizesRepoGroupTreeAndDirectFiles() {
        val repo = com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/cnb/feedback")
        assertTrue(repo is com.yunx.app.data.network.CnbLinkType.Repository)
        assertEquals("cnb/feedback", (repo as com.yunx.app.data.network.CnbLinkType.Repository).repoPath)

        val tree = com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/cnb/feedback/-/tree/main/src/main")
        assertTrue(tree is com.yunx.app.data.network.CnbLinkType.Repository)
        tree as com.yunx.app.data.network.CnbLinkType.Repository
        assertEquals("main", tree.ref)
        assertEquals("src/main", tree.subPath)

        val group = com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/cnb")
        assertTrue(group is com.yunx.app.data.network.CnbLinkType.Group)
        assertEquals("cnb", (group as com.yunx.app.data.network.CnbLinkType.Group).slug)

        val raw = com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/cnb/feedback/-/git/raw/main/README.md")
        assertTrue(raw is com.yunx.app.data.network.CnbLinkType.DirectFile)
        assertEquals("README.md", (raw as com.yunx.app.data.network.CnbLinkType.DirectFile).fileName)

        val asset = com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/cnb/feedback/-/releases/download/v1.0/app.apk")
        assertTrue(asset is com.yunx.app.data.network.CnbLinkType.DirectFile)
        assertEquals("app.apk", (asset as com.yunx.app.data.network.CnbLinkType.DirectFile).fileName)

        assertEquals(null, com.yunx.app.data.network.CnbLinkParser.parse("https://github.com/Moirania/nuonuo-parse"))
        assertEquals(null, com.yunx.app.data.network.CnbLinkParser.parse("https://cnb.cool/login"))
    }

    @Test
    fun cnbApiUrlBuildersEncodePathsCorrectly() {
        assertEquals(
            "https://cnb.cool/cnb/feedback/-/git/raw/main/docs/%E6%8C%87%E5%8D%97.md",
            com.yunx.app.data.network.CnbApi.rawUrl("cnb/feedback", "main", "docs/指南.md"),
        )
        assertEquals(
            "https://cnb.cool/cnb/feedback/-/git/archive/v1.0.zip",
            com.yunx.app.data.network.CnbApi.archiveZipUrl("cnb/feedback", "v1.0"),
        )
        assertEquals(
            "https://cnb.cool/cnb/feedback/-/releases/download/v1.0/app-release.apk",
            com.yunx.app.data.network.CnbApi.releaseDownloadUrl("cnb/feedback", "v1.0", "app-release.apk"),
        )
    }

    @Test
    fun cleanFileNameStripsHashtagsAndKeepsExtension() {
        val cleaned = CaptionCleaner.cleanFileName("~#数码玩机攻略 #小米18 #手机测评.mp4")
        assertTrue(cleaned.endsWith(".mp4"))
        assertFalse(cleaned.contains("#"))
        assertTrue(cleaned.contains("数码玩机攻略") || cleaned.isNotBlank())

        val cs = CaptionCleaner.cleanFileName("C#笔记.mp4")
        assertTrue(cs.endsWith(".mp4"))
        assertTrue(cs.contains("C"))

        val long = CaptionCleaner.cleanFileName("很长正文".repeat(30) + " #标签.mp4")
        assertTrue(long.length <= 69)
        assertTrue(long.endsWith(".mp4"))
    }

    @Test
    fun unsupportedLinksAreRejectedWithClearChineseMessage() {
        assertNotNull(io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage("magnet:?xt=urn:btih:abcdef123456"))
        assertNotNull(io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage("https://t.me/somechannel/123"))
        assertNotNull(io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage("tg://resolve?domain=abc"))
        assertEquals(null, io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage("https://www.youtube.com/watch?v=abc"))
        assertEquals(null, io.github.moirania.nuonuoparse.ui.components.unsupportedLinkMessage("https://cnb.cool/cnb/feedback"))
    }

    @Test
    fun ytDlpSiteBrandLogosAreMappedAndPresent() {
        val youtube = io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo("YouTube")
        val x = io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo("Twitter")
        val tiktok = io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo("TikTok")
        val ins = io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo("Instagram")
        assertNotNull(youtube)
        assertNotNull(x)
        assertNotNull(tiktok)
        assertNotNull(ins)
        assertEquals(4, setOf(youtube, x, tiktok, ins).size)
        assertEquals(null, io.github.moirania.nuonuoparse.ui.components.ytDlpSiteLogo("UnknownSite"))
    }

    @Test
    fun cnbDrawablesAndPlatformEnumExist() {
        assertEquals("CNB", com.yunx.app.data.network.SharePlatform.CNB.name)
        assertTrue(com.yunx.app.R.drawable.logo_youtube != 0)
        assertTrue(com.yunx.app.R.drawable.logo_x != 0)
        assertTrue(com.yunx.app.R.drawable.logo_tiktok != 0)
        assertTrue(com.yunx.app.R.drawable.logo_instagram != 0)
        assertTrue(com.yunx.app.R.drawable.logo_cnb != 0)
        assertTrue(io.github.moirania.nuonuoparse.R.drawable.ic_qr_code != 0)
    }
}
