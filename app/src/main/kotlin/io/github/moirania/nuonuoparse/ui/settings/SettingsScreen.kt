/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yunx.app.data.prefs.SettingsRepository
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.ui.components.formatSpeed
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import io.github.moirania.nuonuoparse.ui.dialogs.AboutDialog
import io.github.moirania.nuonuoparse.ui.dialogs.DonationDialog
import io.github.moirania.nuonuoparse.ui.dialogs.HelpDialog
import io.github.moirania.nuonuoparse.ui.dialogs.LicensesDialog
import io.github.moirania.nuonuoparse.ui.dialogs.QqGroupDialog
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Feedback1
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    darkMode: Int,
    onDarkModeChange: (Int) -> Unit,
    onShowAntiResale: () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    val scrollBehavior = MiuixScrollBehavior()

    // SharedPreferences 不是可观察状态：每次写入后递增 revision，触发相关行重新读取。
    var revision by remember { mutableIntStateOf(0) }

    val quarkNoSave = remember(revision) { settings.quarkNoSaveDownload }
    val multiAccount = remember(revision) { settings.multiAccountDownload }
    val multiSource = remember(revision) { settings.multiSourceDownload }
    val mediaNamingDetailed = remember(revision) { settings.mediaNamingDetailed }
    val batchFolder = remember(revision) { settings.batchDownloadFolderEnabled }
    val maxConcurrent = remember(revision) { settings.maxConcurrentDownloads }
    val downloadThreads = remember(revision) { settings.downloadThreads }
    val keepDownloadWhenLocked = remember(revision) { settings.keepDownloadWhenLocked }
    val notificationShowSpeed = remember(revision) { settings.notificationShowSpeed }
    val retryCount = remember(revision) { settings.downloadRetryCount }
    val speedLimit = remember(revision) { settings.downloadSpeedLimit }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showConcurrencyDialog by remember { mutableStateOf(false) }
    var showThreadsDialog by remember { mutableStateOf(false) }
    var showRetryDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showQq by remember { mutableStateOf(false) }
    var showDonation by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    val themeLabel = when (darkMode) {
        1 -> "浅色"
        2 -> "深色"
        else -> "跟随系统"
    }
    val speedLimitLabel = if (speedLimit <= 0L) "不限速" else formatSpeed(speedLimit)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        TopAppBar(
            title = "设置",
            largeTitle = "设置",
            subtitle = "按你的习惯调教糯糯",
            scrollBehavior = scrollBehavior,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            // ---------- 外观 ----------
            item { SmallTitle(text = "外观") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = "深色模式",
                        summary = themeLabel,
                        startAction = { SettingIcon(MiuixIcons.Symbol.DisplayBrightness) },
                        onClick = { showThemeDialog = true },
                    )
                }
            }

            // ---------- 解析 ----------
            item { SmallTitle(text = "解析") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    SwitchPreference(
                        checked = quarkNoSave,
                        onCheckedChange = {
                            settings.quarkNoSaveDownload = it
                            revision++
                        },
                        title = "夸克免转存取链",
                        summary = "不转存到你的网盘，直接换取下载直链；关闭后先转存到临时目录再取链",
                    )
                    SwitchPreference(
                        checked = multiAccount,
                        onCheckedChange = {
                            settings.multiAccountDownload = it
                            if (!it) settings.disableMultiSource()
                            revision++
                        },
                        title = "多账号下载（实验性）",
                        summary = "批量下载时轮换已登录的账号取链，绕开单账号的并发与限速",
                    )
                    SwitchPreference(
                        checked = multiSource,
                        onCheckedChange = {
                            settings.multiSourceDownload = it
                            revision++
                        },
                        title = "单文件多源分片（实验性）",
                        summary = "同一文件用多个账号各取一条直链，分片轮流交给不同直链下载；需先开启多账号下载",
                        enabled = multiAccount,
                    )
                    SwitchPreference(
                        checked = mediaNamingDetailed,
                        onCheckedChange = {
                            settings.mediaNamingDetailed = it
                            revision++
                        },
                        title = "详细文件命名",
                        summary = "视频与图集按「平台_作者(@ID)_标题_类型_序号」命名",
                    )
                    SwitchPreference(
                        checked = batchFolder,
                        onCheckedChange = {
                            settings.batchDownloadFolderEnabled = it
                            revision++
                        },
                        title = "批量下载新建文件夹",
                        summary = "多文件下载按作品标题建立子文件夹；关闭后直接平铺到下载目录",
                    )
                }
            }

            // ---------- 下载 ----------
            item { SmallTitle(text = "下载") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = "同时下载任务数",
                        summary = "$maxConcurrent 个",
                        onClick = { showConcurrencyDialog = true },
                    )
                    ArrowPreference(
                        title = "单个任务下载线程数",
                        summary = "$downloadThreads 线程",
                        onClick = { showThreadsDialog = true },
                    )
                    ArrowPreference(
                        title = "下载限速",
                        summary = speedLimitLabel,
                        onClick = { showSpeedDialog = true },
                    )
                    ArrowPreference(
                        title = "下载失败自动重试",
                        summary = "$retryCount 次",
                        onClick = { showRetryDialog = true },
                    )
                    SwitchPreference(
                        checked = keepDownloadWhenLocked,
                        onCheckedChange = {
                            settings.keepDownloadWhenLocked = it
                            revision++
                        },
                        title = "锁屏后保持下载",
                        summary = "下载时持有 WakeLock，尽量避免锁屏后被系统冻结",
                    )
                    SwitchPreference(
                        checked = notificationShowSpeed,
                        onCheckedChange = {
                            settings.notificationShowSpeed = it
                            revision++
                        },
                        title = "通知栏显示下载速度",
                        summary = "完整通知会显示进度条和实时速度；关闭后只提示正在下载",
                    )
                }
            }

            // ---------- 其他 ----------
            item { SmallTitle(text = "其他") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = "使用帮助",
                        summary = "三步把链接变成文件",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Help) },
                        onClick = { showHelp = true },
                    )
                    ArrowPreference(
                        title = "QQ 交流群",
                        summary = "扫码加入，一起催更和交流用法",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Community) },
                        onClick = { showQq = true },
                    )
                    ArrowPreference(
                        title = "请作者喝杯奶茶",
                        summary = "打赏完全自愿，不影响任何功能",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Gift) },
                        onClick = { showDonation = true },
                    )
                    ArrowPreference(
                        title = "开源许可",
                        summary = "YunX · link-downloader · Miuix · Sarasa",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Book) },
                        onClick = { showLicenses = true },
                    )
                    ArrowPreference(
                        title = "关于糯糯",
                        summary = "NuoNuo · ${BuildConfig.VERSION_NAME}",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Info) },
                        onClick = { showAbout = true },
                    )
                    ArrowPreference(
                        title = "开源免费 · 禁止倒卖",
                        summary = "本软件永久免费，买来的说明被骗了",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Feedback1) },
                        onClick = onShowAntiResale,
                    )
                }
            }

            item {
                Text(
                    text = "NuoNuo（糯糯）${BuildConfig.VERSION_NAME} · 开源免费 · AGPL-3.0",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    // ---------- 弹窗 ----------
    ChoiceDialog(
        show = showThemeDialog,
        title = "深色模式",
        options = listOf(
            "跟随系统" to "跟随系统的深浅色设置自动切换",
            "浅色" to "始终使用香蕉牛奶浅色主题",
            "深色" to "始终使用深色主题，夜里不刺眼",
        ),
        selectedIndex = darkMode,
        onSelect = { onDarkModeChange(it) },
        onDismiss = { showThemeDialog = false },
    )
    ChoiceDialog(
        show = showConcurrencyDialog,
        title = "同时下载任务数",
        summary = "同时进行的下载任务上限，超出的任务会排队等待",
        options = listOf(1, 2, 3, 4, 5).map { "$it 个" to if (it == 3) "默认" else "" },
        selectedIndex = (maxConcurrent - 1).coerceIn(0, 4),
        onSelect = {
            settings.maxConcurrentDownloads = it + 1
            revision++
        },
        onDismiss = { showConcurrencyDialog = false },
    )
    val threadOptions = listOf(8, 16, 32, 64, 128)
    ChoiceDialog(
        show = showThreadsDialog,
        title = "单个任务下载线程数",
        summary = "分片并发数越多通常越快，但太大会被部分网盘限速",
        options = threadOptions.map { "$it 线程" to if (it == 32) "默认" else "" },
        selectedIndex = threadOptions.indexOf(downloadThreads).takeIf { it >= 0 }
            ?: threadOptions.indexOfFirst { it >= downloadThreads }.coerceAtLeast(0),
        onSelect = {
            settings.downloadThreads = threadOptions[it]
            revision++
        },
        onDismiss = { showThreadsDialog = false },
    )
    val retryOptions = listOf(0, 1, 3, 5, 10)
    ChoiceDialog(
        show = showRetryDialog,
        title = "下载失败自动重试",
        summary = "任务失败后自动重试的次数，0 表示不自动重试",
        options = retryOptions.map { "$it 次" to if (it == 3) "默认" else "" },
        selectedIndex = retryOptions.indexOf(retryCount).takeIf { it >= 0 } ?: 2,
        onSelect = {
            settings.downloadRetryCount = retryOptions[it]
            revision++
        },
        onDismiss = { showRetryDialog = false },
    )
    val speedOptions = listOf(0L, 1L shl 20, 2L shl 20, 5L shl 20, 10L shl 20)
    ChoiceDialog(
        show = showSpeedDialog,
        title = "下载限速",
        summary = "限制单个下载任务的最大速度，0 表示不限速",
        options = speedOptions.map {
            (if (it <= 0L) "不限速" else formatSpeed(it)) to if (it <= 0L) "默认" else ""
        },
        selectedIndex = speedOptions.indexOf(speedLimit).takeIf { it >= 0 } ?: 0,
        onSelect = {
            settings.downloadSpeedLimit = speedOptions[it]
            revision++
        },
        onDismiss = { showSpeedDialog = false },
    )

    HelpDialog(show = showHelp, onDismiss = { showHelp = false })
    QqGroupDialog(show = showQq, onDismiss = { showQq = false })
    DonationDialog(show = showDonation, onDismiss = { showDonation = false })
    LicensesDialog(show = showLicenses, onDismiss = { showLicenses = false })
    AboutDialog(show = showAbout, onDismiss = { showAbout = false })
}

@Composable
private fun SettingIcon(icon: top.yukonga.miuix.kmp.symbol.VariableSymbol) {
    Icon(
        imageVector = rememberSymbolIcon(icon),
        contentDescription = null,
        modifier = Modifier.size(22.dp),
        tint = MiuixTheme.colorScheme.primary,
    )
}

@Composable
private fun ChoiceDialog(
    show: Boolean,
    title: String,
    options: List<Pair<String, String>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    summary: String? = null,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEachIndexed { index, (optionTitle, optionSummary) ->
                RadioButtonPreference(
                    title = optionTitle,
                    summary = optionSummary.ifBlank { null },
                    selected = index == selectedIndex,
                    onClick = {
                        onSelect(index)
                        onDismiss()
                    },
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}
