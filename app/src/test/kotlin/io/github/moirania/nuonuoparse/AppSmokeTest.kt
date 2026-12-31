/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import android.content.Context
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.ui.viewmodel.DownloadViewModel
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.ui.AppRoot
import io.github.moirania.nuonuoparse.util.ClipboardLinkDetector
import io.github.moirania.nuonuoparse.ui.login.toNetdiskLoginKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NuonuoApp::class, qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun exists(text: String): Boolean =
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun clickText(text: String) {
        val node = composeRule.onAllNodesWithText(text)[0]
        runCatching { node.performScrollTo() }
        node.performClick()
        composeRule.waitForIdle()
    }

    private fun clickClickable(text: String) {
        composeRule.onAllNodes(hasText(text) and hasClickAction())[0].performClick()
        composeRule.waitForIdle()
    }

    private fun scrollTo(text: String) {
        composeRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(text))
        composeRule.waitForIdle()
    }

    @Test
    fun viewModelsCanBeCreated() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolve = ResolveViewModel.Factory.createDefault(context).create(ResolveViewModel::class.java)
        assertNotNull(resolve)
        val download = DownloadViewModel.Factory(DownloadManagerHolder.get(context))
            .create(DownloadViewModel::class.java)
        assertNotNull(download)
    }

    @Test
    fun appRootShowsHomeAndAntiResaleDialog() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        assertNotNull(composeRule.onAllNodesWithText("NuoNuo（糯糯）").fetchSemanticsNodes().firstOrNull())
        assertNotNull(composeRule.onAllNodesWithText("开源免费 · 禁止倒卖").fetchSemanticsNodes().firstOrNull())
    }

    @Test
    fun emptyInputShowsInlineError() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        clickText("解析一下")
        assertNotNull(composeRule.onAllNodesWithText("先把链接粘贴进来哦").fetchSemanticsNodes().firstOrNull())
    }

    @Test
    fun settingsTogglesAndDialogsWork() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")

        clickText("设置")
        assertNotNull(composeRule.onAllNodesWithText("深色模式").fetchSemanticsNodes().firstOrNull())

        // 开关设置项：点击行即可切换，并写入 SharedPreferences
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        val before = settings.quarkNoSaveDownload
        scrollTo("夸克免转存取链")
        clickText("夸克免转存取链")
        assertEquals(!before, settings.quarkNoSaveDownload)
        // 还原，避免影响其他用例
        settings.quarkNoSaveDownload = before

        // 关于弹窗
        scrollTo("关于糯糯")
        clickText("关于糯糯")
        assertNotNull(composeRule.onAllNodesWithText("开源致谢").fetchSemanticsNodes().firstOrNull())
        clickText("关闭")
        assertFalse(exists("开源致谢"))

        // 主题与外观弹窗
        scrollTo("深色模式")
        clickText("深色模式")
        assertNotNull(composeRule.onAllNodesWithText("跟随系统").fetchSemanticsNodes().firstOrNull())
        assertNotNull(composeRule.onAllNodesWithText("浅色").fetchSemanticsNodes().firstOrNull())
        clickText("深色")
        assertNotNull(composeRule.onAllNodesWithText("深色").fetchSemanticsNodes().firstOrNull())
        clickText("完成")
        assertFalse(exists("跟随系统"))

        // 下载页（「下载」同时是设置页的小标题，这里点底部导航栏那个可点击项）
        clickClickable("下载")
        assertNotNull(composeRule.onAllNodesWithText("还没有下载任务").fetchSemanticsNodes().firstOrNull())
    }

    @Test
    fun homeContentScrolls() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        scrollTo("支持的平台")
    }

    @Test
    fun themePresetsCanBeSelectedAndPersisted() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPrefs(context)
        val originalPreset = prefs.themePreset
        val originalDark = prefs.darkMode
        try {
            composeRule.setContent { AppRoot() }
            composeRule.waitForIdle()
            clickText("我知道了")
            clickText("设置")

            scrollTo("主题配色")
            clickText("主题配色")
            assertNotNull(composeRule.onAllNodesWithText("香蕉牛奶").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("落日珊瑚").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("摩卡可可").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("樱花奶昔").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("自定义主题").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("导入主题图片").fetchSemanticsNodes().firstOrNull())

            clickText("樱花奶昔")
            clickText("完成")
            assertEquals("sakura", prefs.themePreset)

            // 自定义字体入口
            scrollTo("自定义字体")
            clickText("自定义字体")
            assertNotNull(composeRule.onAllNodesWithText("选择字体文件").fetchSemanticsNodes().firstOrNull())
            assertTrue(
                composeRule.onAllNodesWithText("Maple Mono CN", substring = true)
                    .fetchSemanticsNodes().isNotEmpty(),
            )
            clickText("关闭")
        } finally {
            prefs.themePreset = originalPreset
            prefs.darkMode = originalDark
        }
    }

    @Test
    fun authorWordsDialogShowsContacts() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        clickText("设置")

        scrollTo("想对用户说的话")
        clickText("想对用户说的话")
        assertTrue(
            composeRule.onAllNodesWithText("易性症", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("12356", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("3633190269", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("208181604", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("1128443365", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("16 岁", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        clickText("关闭")

        // 请作者喝奶茶弹窗
        scrollTo("请作者喝杯奶茶")
        clickText("请作者喝杯奶茶")
        assertTrue(
            composeRule.onAllNodesWithText("完全自愿", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        // 赞赏码点击放大 -> 全屏查看器出现保存到相册按钮
        clickText("放大查看图片（可缩放、保存到相册）")
        assertTrue(
            composeRule.onAllNodesWithText("保存到相册", substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        // 点击最上层全屏查看器的关闭按钮，底层赞赏弹窗应保持打开
        val closeNodes = composeRule.onAllNodesWithText("关闭")
        val lastIdx = closeNodes.fetchSemanticsNodes().lastIndex
        closeNodes[lastIdx].performClick()
        composeRule.waitForIdle()
        assertTrue(exists("请作者喝杯奶茶"))
        clickText("关闭")
    }

    @Test
    fun loginScreenOpensFromSettingsAndReturns() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        clickText("设置")

        scrollTo("夸克网盘")
        clickText("夸克网盘")
        assertNotNull(composeRule.onAllNodesWithText("夸克网盘登录").fetchSemanticsNodes().firstOrNull())
        // YunX 原版夸克登录页：首次进入弹登录教程，顶栏有「保存」按钮
        if (exists("登录教程")) clickText("知道了")
        assertTrue(exists("保存"))

        composeRule.onAllNodes(hasContentDescription("返回") and hasClickAction())[0].performClick()
        composeRule.waitForIdle()
        scrollTo("夸克网盘")
        assertTrue(exists("夸克网盘"))
        assertFalse(exists("登录教程"))
    }

    @Test
    fun clipboardLinkDetectorExtractsCommonLinks() {
        val youtube = ClipboardLinkDetector.extract("看看这个视频 https://youtu.be/dQw4w9WgXcQ 哈哈")
        assertNotNull(youtube)
        assertEquals("https://youtu.be/dQw4w9WgXcQ", youtube!!.url)
        assertEquals("YouTube", youtube.platformLabel)

        val quark = ClipboardLinkDetector.extract("我用夸克网盘分享了「资料」，点击链接即可保存。https://pan.quark.cn/s/abc123def，提取码：1234")
        assertNotNull(quark)
        assertEquals("https://pan.quark.cn/s/abc123def", quark!!.url)
        assertEquals("夸克网盘", quark.platformLabel)

        val magnet = ClipboardLinkDetector.extract("magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567")
        assertNotNull(magnet)
        assertEquals("磁力链接", magnet!!.platformLabel)

        assertEquals(null, ClipboardLinkDetector.extract("这段话里没有链接"))
        assertEquals(null, ClipboardLinkDetector.extract("   "))
    }
    @Test
    fun fileOpenerAndLoginMappingHelpersWork() {
        assertEquals("application/vnd.android.package-archive", io.github.moirania.nuonuoparse.util.DownloadFileOpener.mimeOf("a.apk"))
        assertEquals("video/mp4", io.github.moirania.nuonuoparse.util.DownloadFileOpener.mimeOf("demo.MP4"))
        assertTrue(io.github.moirania.nuonuoparse.util.DownloadFileOpener.isImage("photo.png"))
        assertFalse(io.github.moirania.nuonuoparse.util.DownloadFileOpener.isImage("demo.zip"))
        assertEquals(
            "/storage/emulated/0/Download/糯糯/a.mp4",
            io.github.moirania.nuonuoparse.util.DownloadFileOpener.primaryPath(
                "/storage/emulated/0/Download/糯糯/a.mp4\n/storage/emulated/0/Download/糯糯/a.part",
            ),
        )
        assertEquals("quark", com.yunx.app.data.network.SharePlatform.QUARK.toNetdiskLoginKey())
        assertEquals("pan123", com.yunx.app.data.network.SharePlatform.PAN123.toNetdiskLoginKey())
        assertEquals(null, com.yunx.app.data.network.SharePlatform.GITHUB.toNetdiskLoginKey())
    }

    @Test
    fun homeShowsFeatureToolsAndDirectLinkDialog() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("nuonuo_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_check_update", false).apply()
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        scrollTo("链接转直链分享")
        assertTrue(exists("批量解析链接"))
        assertTrue(exists("网页资源嗅探"))
        assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Cookie 导入")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("解析内核更新")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("检查应用更新")).fetchSemanticsNodes().isNotEmpty())
        scrollTo("更多网站（yt-dlp 通用引擎）")
        assertTrue(composeRule.onAllNodesWithText("YouTube").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Instagram").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("TikTok").fetchSemanticsNodes().isNotEmpty())
        scrollTo("链接转直链分享")
        clickText("链接转直链分享")
        assertTrue(exists("链接解析成直链 · 分享"))
        assertTrue(exists("解析成直链"))
        assertTrue(exists("从剪贴板粘贴"))
    }

    @Test
    fun helpAndLicenseDialogsContainExpandedContent() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("nuonuo_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_check_update", false).apply()
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        clickText("设置")

        scrollTo("使用帮助")
        clickText("使用帮助")
        assertTrue(composeRule.onAllNodesWithText("视频文案", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("YunX", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("网页嗅探不解 DRM", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Telegram MTProto", substring = true).fetchSemanticsNodes().isNotEmpty())
        clickText("关闭")
        assertFalse(exists("视频文案一键复制：自动忽略"))

        scrollTo("开源许可")
        clickText("开源许可")
        assertTrue(composeRule.onAllNodesWithText("Maple Mono CN", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("SIL Open Font License 1.1", substring = true).fetchSemanticsNodes().isNotEmpty())
        clickText("关闭")
    }

    @Test
    fun downloadsScreenShowsAlignedIconButtons() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = com.yunx.app.data.db.AppDatabase.get(ctx)
        var insertedId = -1L
        kotlinx.coroutines.runBlocking {
            insertedId = db.downloadTaskDao().insert(
                com.yunx.app.data.db.DownloadTaskEntity(
                    url = "https://example.com/test.bin",
                    fileName = "test_ui_task.bin",
                    totalSize = 1024L,
                    status = com.yunx.app.data.db.DownloadTaskEntity.STATUS_PAUSED,
                )
            )
        }
        try {
            val vm = DownloadViewModel.Factory(DownloadManagerHolder.get(ctx)).create(DownloadViewModel::class.java)
            composeRule.setContent {
                io.github.moirania.nuonuoparse.ui.theme.NuonuoTheme(
                    darkMode = 0,
                    themePreset = "banana",
                    customThemeColor = 0xFFF2B705.toInt(),
                    customThemeStyle = "TonalSpot",
                    fontPath = null,
                ) {
                    io.github.moirania.nuonuoparse.ui.downloads.DownloadsScreen(vm)
                }
            }
            composeRule.waitUntil(8000) {
                composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("全部暂停")).fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("全部暂停")).fetchSemanticsNodes().isNotEmpty())
            assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("全部继续")).fetchSemanticsNodes().isNotEmpty())
            assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("清空下载列表")).fetchSemanticsNodes().isNotEmpty())
            // 任务行尾的暂停/继续与删除图标也存在，不再挤文字按钮
            assertTrue(composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("删除任务")).fetchSemanticsNodes().isNotEmpty())
        } finally {
            if (insertedId > 0) {
                kotlinx.coroutines.runBlocking { db.downloadTaskDao().delete(insertedId) }
            }
        }
    }

    @Test
    fun threadDialogOffers64And128AndPersistsSelection() {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        val original = settings.downloadThreads
        try {
            composeRule.setContent { AppRoot() }
            composeRule.waitForIdle()
            clickText("我知道了")
            clickText("设置")

            scrollTo("单个任务下载线程数")
            clickText("单个任务下载线程数")
            assertNotNull(composeRule.onAllNodesWithText("64 线程").fetchSemanticsNodes().firstOrNull())
            assertNotNull(composeRule.onAllNodesWithText("128 线程").fetchSemanticsNodes().firstOrNull())

            clickText("128 线程")
            assertEquals(128, settings.downloadThreads)
            assertEquals(128, settings.downloadThreadsFor(com.yunx.app.data.download.DownloadPlatform.GITHUB))
        } finally {
            settings.downloadThreads = original
        }
    }

    @Test
    fun platformOrderPutsGithubFirstAndQuarkLast() {
        val entries = com.yunx.app.data.network.SharePlatform.entries
        assertEquals(com.yunx.app.data.network.SharePlatform.GITHUB, entries.first())
        assertEquals(com.yunx.app.data.network.SharePlatform.CNB, entries[1])
        assertEquals(com.yunx.app.data.network.SharePlatform.QUARK, entries.last())
        assertEquals(entries.size, entries.toSet().size)
        assertEquals(10, io.github.moirania.nuonuoparse.ui.theme.ThemePresets.size)
    }

    @Test
    fun settingsThreadSupportDialogAndSlideshowBgmSwitchWork() {
        composeRule.setContent { AppRoot() }
        composeRule.waitForIdle()
        clickText("我知道了")
        clickText("设置")

        scrollTo("各平台线程支持说明")
        clickText("各平台线程支持说明")
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(hasText("迅雷网盘：固定 8 线程", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("城通网盘", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        clickText("知道了")

        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        val before = settings.slideshowBgmEnabled
        scrollTo("图文合成视频带背景音乐")
        clickText("图文合成视频带背景音乐")
        assertEquals(!before, settings.slideshowBgmEnabled)
        settings.slideshowBgmEnabled = before
    }
}
