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
import io.github.moirania.nuonuoparse.ui.login.toNetdiskLoginKey
import io.github.moirania.nuonuoparse.util.ClipboardLinkDetector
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

    @Test
    fun giteeLinkParserAndUrlBuildersWork() {
        val repo = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/oschina/git-osc")
        assertTrue(repo is com.yunx.app.data.network.GiteeLinkType.Repository)
        assertEquals("oschina/git-osc", (repo as com.yunx.app.data.network.GiteeLinkType.Repository).repoPath)

        val tree = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/oschina/git-osc/tree/master/src")
        assertTrue(tree is com.yunx.app.data.network.GiteeLinkType.Repository)
        val t = tree as com.yunx.app.data.network.GiteeLinkType.Repository
        assertEquals("master", t.ref)
        assertEquals("src", t.subPath)

        val blob = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/oschina/git-osc/blob/master/a%20b.txt")
        assertTrue(blob is com.yunx.app.data.network.GiteeLinkType.DirectFile)
        assertEquals("a b.txt", (blob as com.yunx.app.data.network.GiteeLinkType.DirectFile).fileName)
        assertEquals("https://gitee.com/oschina/git-osc/raw/master/a%20b.txt", blob.url)

        val raw = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/a/b/raw/master/README.md")
        assertTrue(raw is com.yunx.app.data.network.GiteeLinkType.DirectFile)

        val rel = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/a/b/releases/download/4.0.0/app.deb")
        assertTrue(rel is com.yunx.app.data.network.GiteeLinkType.DirectFile)
        assertEquals("app.deb", (rel as com.yunx.app.data.network.GiteeLinkType.DirectFile).fileName)

        val user = com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/oschina")
        assertTrue(user is com.yunx.app.data.network.GiteeLinkType.User)
        assertEquals("oschina", (user as com.yunx.app.data.network.GiteeLinkType.User).username)

        assertEquals(null, com.yunx.app.data.network.GiteeLinkParser.parse("https://gitee.com/login"))
        assertEquals(null, com.yunx.app.data.network.GiteeLinkParser.parse("https://github.com/a/b"))
        assertEquals(null, com.yunx.app.data.network.GiteeLinkParser.parse("没有链接的文本"))

        assertEquals(
            "https://gitee.com/owner/repo/raw/master/%E7%9B%AE%E5%BD%95/%E4%B8%AD%E6%96%87%20a.txt",
            com.yunx.app.data.network.GiteeApi.rawUrl("owner/repo", "master", "目录/中文 a.txt"),
        )
        assertEquals(
            "https://gitee.com/owner/repo/releases/download/v1.0.0/app%20win.zip",
            com.yunx.app.data.network.GiteeApi.releaseDownloadUrl("owner/repo", "v1.0.0", "app win.zip"),
        )
    }

    @Test
    fun ctfileLinkParserExtractsKindIdAndPasscode() {
        val f = com.yunx.app.data.network.CtfileLinkParser.parse("https://url05.ctfile.com/f/13660405-17569923152821-f881e7?p=6770")
        assertNotNull(f)
        assertEquals("file", f!!.kind)
        assertEquals("13660405-17569923152821-f881e7", f.id)
        assertEquals("6770", f.passcode)
        assertEquals("https://url05.ctfile.com", f.origin)

        val d = com.yunx.app.data.network.CtfileLinkParser.parse("https://ctfile.gfdgdxi.top/d/31540479-61635610-54327c?p=2061")
        assertNotNull(d)
        assertEquals("dir", d!!.kind)
        assertEquals("2061", d.passcode)

        val textPass = com.yunx.app.data.network.CtfileLinkParser.parse(
            "城通分享 https://url20.ctfile.com/l/123456-abcdef-123456 （访问密码：3389）",
        )
        assertNotNull(textPass)
        assertEquals("list", textPass!!.kind)
        assertEquals("3389", textPass.passcode)

        val pwdArg = com.yunx.app.data.network.CtfileLinkParser.parse(
            "https://www.ctfile.com/share/abcd-1234-efgh",
            pwd = "pw99",
        )
        assertNotNull(pwdArg)
        assertEquals("share", pwdArg!!.kind)
        assertEquals("pw99", pwdArg.passcode)

        val hashLink = com.yunx.app.data.network.CtfileLinkParser.parse("https://www.ctfile.com/#/s/abcd-1234-efgh?p=7788")
        assertNotNull(hashLink)
        assertEquals("share", hashLink!!.kind)
        assertEquals("7788", hashLink.passcode)

        assertEquals(null, com.yunx.app.data.network.CtfileLinkParser.parse("https://example.com/f/123-456"))
        assertEquals(null, com.yunx.app.data.network.CtfileLinkParser.parse("https://www.ctfile.com/about"))
    }

    @Test
    fun platformTokenStoreNormalizeAndMaskDoNotLeakSecret() {
        assertEquals("abc.def-123", com.yunx.app.data.network.PlatformTokenStore.normalizeToken("  Bearer abc.def-123  "))
        assertEquals("tok_123", com.yunx.app.data.network.PlatformTokenStore.normalizeToken("token tok_123"))
        assertEquals("", com.yunx.app.data.network.PlatformTokenStore.maskToken(""))
        val masked = com.yunx.app.data.network.PlatformTokenStore.maskToken("ghp_1234567890abcdefghij")
        assertTrue(masked.contains("****"))
        assertFalse(masked.contains("1234567890"))
        assertEquals(null, com.yunx.app.data.network.SharePlatform.GITEE.toNetdiskLoginKey())
        assertEquals(null, com.yunx.app.data.network.SharePlatform.CTFILE.toNetdiskLoginKey())
        assertEquals(4, io.github.moirania.nuonuoparse.ui.login.TokenLoginItems.size)
        assertTrue(ClipboardLinkDetector.extract("https://gitee.com/a/b")!!.platformLabel == "Gitee")
        assertEquals("城通网盘", ClipboardLinkDetector.extract("https://url05.ctfile.com/f/1-2-abc?p=1")!!.platformLabel)
    }

    @Test
    fun slideshowSpecComputesAlignedCanvasDurationAndNames() {
        assertEquals(1072 to 1920, com.yunx.app.data.download.SlideshowSpec.targetSize(1080, 1920))
        assertEquals(1072 to 1440, com.yunx.app.data.download.SlideshowSpec.targetSize(1080, 1440))
        assertEquals(1920 to 1072, com.yunx.app.data.download.SlideshowSpec.targetSize(1920, 1080))
        assertEquals(1072 to 1920, com.yunx.app.data.download.SlideshowSpec.targetSize(720, 1280))
        // 小图会放大到长边 720 以上，且始终 16 对齐
        val tiny = com.yunx.app.data.download.SlideshowSpec.targetSize(100, 100)
        assertEquals(0, tiny.first % 16)
        assertEquals(0, tiny.second % 16)
        assertTrue(tiny.first >= 720)

        assertEquals(300, com.yunx.app.data.download.SlideshowSpec.totalFrames(4))
        assertEquals(10_000_000L, com.yunx.app.data.download.SlideshowSpec.durationUs(4))
        assertEquals(1_764_000L, com.yunx.app.data.download.SlideshowSpec.audioTargetBytes(10_000_000L, 44100, 2))
        assertTrue(com.yunx.app.data.download.SlideshowSpec.videoBitrate(1072, 1920) in 1_500_000..10_000_000)
        assertEquals("测试_轮播.mp4", com.yunx.app.data.download.SlideshowSpec.outputFileName("测试 #话题"))
        assertEquals("图文_轮播.mp4", com.yunx.app.data.download.SlideshowSpec.outputFileName("   "))
    }

    @Test
    fun slideshowBgmSettingDefaultsOnAndPersists() {
        val settings = com.yunx.app.data.prefs.SettingsRepository(ApplicationProvider.getApplicationContext())
        val original = settings.slideshowBgmEnabled
        try {
            settings.slideshowBgmEnabled = false
            assertFalse(settings.slideshowBgmEnabled)
            settings.slideshowBgmEnabled = true
            assertTrue(settings.slideshowBgmEnabled)
        } finally {
            settings.slideshowBgmEnabled = original
        }
    }

    @Test
    fun threadSupportExplainsLimitsPerPlatform() {
        val support = com.yunx.app.data.download.DownloadThreadSupport
        assertEquals(8, support.effectiveThreads(com.yunx.app.data.download.DownloadPlatform.XUNLEI, 128))
        assertEquals(2, support.effectiveThreads(com.yunx.app.data.download.DownloadPlatform.CTFILE, 128))
        assertEquals(128, support.effectiveThreads(com.yunx.app.data.download.DownloadPlatform.QUARK, 128))
        assertEquals(64, support.effectiveThreads(com.yunx.app.data.download.DownloadPlatform.GITHUB, 64))
        assertEquals(128, support.effectiveThreads(com.yunx.app.data.download.DownloadPlatform.VIDEO, 128))
        assertFalse(support.usesThreadSetting(com.yunx.app.data.download.DownloadPlatform.XUNLEI))
        assertFalse(support.usesThreadSetting(com.yunx.app.data.download.DownloadPlatform.CTFILE))
        assertFalse(support.usesThreadSetting(com.yunx.app.data.download.DownloadPlatform.MAGNET))
        assertTrue(support.usesThreadSetting(com.yunx.app.data.download.DownloadPlatform.QUARK))
        assertTrue(support.usesThreadSetting(com.yunx.app.data.download.DownloadPlatform.GITHUB))
        listOf("夸克", "迅雷网盘：固定 8 线程", "城通网盘", "磁力链接", "百度 P2P", "HLS", "yt-dlp").forEach {
            assertTrue("缺少线程说明：$it", support.DETAIL.contains(it))
        }
    }

    @Test
    fun downloadThreadsSettingAppliesToAllPlatforms() {
        val settings = com.yunx.app.data.prefs.SettingsRepository(ApplicationProvider.getApplicationContext())
        val original = settings.downloadThreads
        try {
            settings.downloadThreads = 128
            // 设置页只有一个全局线程档位：网盘、GitHub/CNB/Gitee、视频与通用链接都要跟着生效
            listOf(
                com.yunx.app.data.download.DownloadPlatform.GENERIC,
                com.yunx.app.data.download.DownloadPlatform.QUARK,
                com.yunx.app.data.download.DownloadPlatform.BAIDU,
                com.yunx.app.data.download.DownloadPlatform.GITHUB,
                com.yunx.app.data.download.DownloadPlatform.VIDEO,
            ).forEach { assertEquals(128, settings.downloadThreadsFor(it)) }
            // 迅雷固定 8，不随全局档位变化
            assertEquals(8, settings.downloadThreadsFor(com.yunx.app.data.download.DownloadPlatform.XUNLEI))
            settings.downloadThreads = 64
            assertEquals(64, settings.downloadThreadsFor(com.yunx.app.data.download.DownloadPlatform.GITHUB))
            assertEquals(64, settings.downloadThreadsFor(com.yunx.app.data.download.DownloadPlatform.QUARK))
        } finally {
            settings.downloadThreads = original
        }
    }
}
