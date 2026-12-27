/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse

import android.content.Context
import androidx.compose.ui.test.hasClickAction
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

        // 深色模式单选弹窗
        scrollTo("深色模式")
        clickText("深色模式")
        assertNotNull(composeRule.onAllNodesWithText("跟随系统").fetchSemanticsNodes().firstOrNull())
        assertNotNull(composeRule.onAllNodesWithText("浅色").fetchSemanticsNodes().firstOrNull())
        clickText("深色")
        assertNotNull(composeRule.onAllNodesWithText("深色").fetchSemanticsNodes().firstOrNull())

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
}
