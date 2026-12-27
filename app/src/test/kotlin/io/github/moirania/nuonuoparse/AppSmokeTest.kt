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
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.ui.viewmodel.DownloadViewModel
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.ui.AppRoot
import io.github.moirania.nuonuoparse.util.ClipboardLinkDetector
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
        composeRule.onAllNodesWithText(text)[0].performClick()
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
                composeRule.onAllNodesWithText("Sarasa Mono SC", substring = true)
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

        scrollTo("作者的话")
        clickText("作者的话")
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
        assertNotNull(composeRule.onAllNodesWithText("保存登录").fetchSemanticsNodes().firstOrNull())

        composeRule.onAllNodes(hasContentDescription("返回"))[0].performClick()
        composeRule.waitForIdle()
        assertTrue(exists("夸克网盘"))
        assertFalse(exists("保存登录"))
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
}
