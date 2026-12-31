/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.settings

import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.data.download.DownloadThreadSupport
import com.yunx.app.data.network.PlatformTokenStore
import io.github.moirania.nuonuoparse.ui.components.platformLogoColorFilter
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.AppPrefs
import io.github.moirania.nuonuoparse.ui.dialogs.AppUpdateDialog
import io.github.moirania.nuonuoparse.ui.theme.DEFAULT_FONT_LABEL
import io.github.moirania.nuonuoparse.ui.tools.CookieManageDialog
import io.github.moirania.nuonuoparse.ui.tools.KernelUpdateDialog
import io.github.moirania.nuonuoparse.util.AppUpdateController
import io.github.moirania.nuonuoparse.ui.components.formatSpeed
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import io.github.moirania.nuonuoparse.ui.dialogs.AboutDialog
import io.github.moirania.nuonuoparse.ui.dialogs.AuthorWordsDialog
import io.github.moirania.nuonuoparse.ui.dialogs.DonationDialog
import io.github.moirania.nuonuoparse.ui.dialogs.HelpDialog
import io.github.moirania.nuonuoparse.ui.dialogs.LicensesDialog
import io.github.moirania.nuonuoparse.ui.dialogs.QqGroupDialog
import io.github.moirania.nuonuoparse.ui.login.LoginTarget
import io.github.moirania.nuonuoparse.ui.login.NetdiskLoginItems
import io.github.moirania.nuonuoparse.ui.login.TokenLoginItems
import io.github.moirania.nuonuoparse.ui.login.rememberMultiAccountViewModel
import io.github.moirania.nuonuoparse.ui.login.rememberVideoAccountViewModel
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.ui.items.logoRes
import io.github.moirania.nuonuoparse.ui.theme.PRESET_CUSTOM
import io.github.moirania.nuonuoparse.ui.theme.ThemePresets
import io.github.moirania.nuonuoparse.ui.theme.ThemeStyleOptions
import io.github.moirania.nuonuoparse.ui.theme.isValidFontFile
import io.github.moirania.nuonuoparse.ui.theme.themePresetById
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Feedback1
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Video
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Key
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

@Composable
fun SettingsScreen(
    darkMode: Int,
    onDarkModeChange: (Int) -> Unit,
    themePreset: String,
    customThemeColor: Int,
    customThemeStyle: String,
    themeImagePath: String?,
    customFontPath: String?,
    customFontName: String?,
    onAppearanceChange: (preset: String, color: Int, style: String, imagePath: String?) -> Unit,
    onFontChange: (path: String?, name: String?) -> Unit,
    onShowAntiResale: () -> Unit,
    onOpenLogin: (LoginTarget) -> Unit,
    loginRevision: Int,
    updateController: AppUpdateController? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsRepository(context) }
    val appPrefs = remember { AppPrefs(context) }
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
    val slideshowBgm = remember(revision) { settings.slideshowBgmEnabled }
    val keepDownloadWhenLocked = remember(revision) { settings.keepDownloadWhenLocked }
    val notificationShowSpeed = remember(revision) { settings.notificationShowSpeed }
    val retryCount = remember(revision) { settings.downloadRetryCount }
    val speedLimit = remember(revision) { settings.downloadSpeedLimit }

    val multiAccountVm = rememberMultiAccountViewModel()
    val videoAccountVm = rememberVideoAccountViewModel()
    val netdiskAccountLists = NetdiskLoginItems.map { item ->
        multiAccountVm.accountsOf(item.key).collectAsState(initial = emptyList()).value
    }
    val videoLoginState by videoAccountVm.loginState.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showConcurrencyDialog by remember { mutableStateOf(false) }
    var showThreadsDialog by remember { mutableStateOf(false) }
    var showThreadSupportDialog by remember { mutableStateOf(false) }
    var showRetryDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showAuthorWords by remember { mutableStateOf(false) }
    var showQq by remember { mutableStateOf(false) }
    var showDonation by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showCookieDialog by remember { mutableStateOf(false) }
    var showKernelDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var autoCheckUpdate by remember { mutableStateOf(updateController?.autoCheckEnabled ?: true) }

    val themeLabel = when (darkMode) {
        1 -> "浅色"
        2 -> "深色"
        else -> "跟随系统"
    }
    val presetLabel = if (themePreset == PRESET_CUSTOM) "自定义主题" else themePresetById(themePreset).name
    val fontLabel = customFontName?.takeIf { it.isNotBlank() } ?: DEFAULT_FONT_LABEL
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
                    ArrowPreference(
                        title = "主题配色",
                        summary = "$presetLabel · 多种预设，也可以自定义或从图片取色",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Theme) },
                        onClick = { showThemeDialog = true },
                    )
                    ArrowPreference(
                        title = "自定义字体",
                        summary = fontLabel,
                        startAction = { SettingIcon(MiuixIcons.Symbol.Notes) },
                        onClick = { showFontDialog = true },
                    )
                }
            }

            // ---------- 通用解析（yt-dlp）与更新 ----------
            item { SmallTitle(text = "通用解析（yt-dlp）与特色工具") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = "网站 Cookie（cookies.txt / 粘贴 Cookie）",
                        summary = "YouTube、X 等提示需要登录或人机验证时导入，Cookie 只保存在本机私有目录",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Key) },
                        onClick = { showCookieDialog = true },
                    )
                    ArrowPreference(
                        title = "解析内核（yt-dlp）在线更新",
                        summary = "网站改版不用等软件发新版 · PyPI 官方源下载 · SHA-256 校验 · 失败自动回退",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Refresh) },
                        onClick = { showKernelDialog = true },
                    )
                    val prefH = remember(revision) { appPrefs.preferredMaxHeight }
                    ArrowPreference(
                        title = "通用引擎清晰度偏好",
                        summary = when (prefH) {
                            1080 -> "优先 1080P（找不到时再选其它相近清晰度）"
                            720 -> "优先 720P（省流量，兼顾画质）"
                            480 -> "优先 480P"
                            360 -> "优先 360P（最省流量）"
                            else -> "自动最高画质"
                        },
                        startAction = { SettingIcon(MiuixIcons.Symbol.Hd) },
                        onClick = { showQualityDialog = true },
                    )
                    val preferH264 = remember(revision) { appPrefs.preferH264 }
                    SwitchPreference(
                        checked = preferH264,
                        onCheckedChange = {
                            appPrefs.preferH264 = it
                            revision++
                        },
                        title = "优先 H.264（MP4）视频编码",
                        summary = "开启后排序优先选 H.264，合并音轨与系统播放器兼容性更好",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Video) },
                    )
                }
            }

            item { SmallTitle(text = "软件更新") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    val pendingTag = updateController?.availableUpdate?.release?.tagName
                    ArrowPreference(
                        title = "检查更新",
                        summary = if (pendingTag != null) "发现新版本 $pendingTag · 点这里下载更新" else "当前版本 v${BuildConfig.VERSION_NAME} · 点一下检查最新版本",
                        startAction = { SettingIcon(MiuixIcons.Symbol.SystemUpdate) },
                        onClick = { updateController?.openDialogForAvailable() },
                    )
                    SwitchPreference(
                        checked = autoCheckUpdate,
                        onCheckedChange = {
                            autoCheckUpdate = it
                            updateController?.setAutoCheckEnabled(it)
                        },
                        title = "启动时自动检查新版本",
                        summary = "有新版本时在解析首页顶部显示提醒横幅，不强制下载，可跳过某个版本",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Update) },
                    )
                }
            }

            // ---------- 账号与登录 ----------
            item { SmallTitle(text = "网盘账号（登录逻辑与 YunX 一致）") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    NetdiskLoginItems.forEachIndexed { index, item ->
                        val accounts = netdiskAccountLists.getOrNull(index).orEmpty()
                        val primary = accounts.firstOrNull { it.isPrimary } ?: accounts.firstOrNull()
                        val summary = if (accounts.isEmpty()) {
                            "未登录 · 点一下使用官方登录页登录"
                        } else {
                            val name = primary?.remark?.ifBlank { primary.nickname }?.ifBlank { "已登录账号" } ?: "已登录账号"
                            if (accounts.size > 1) "已登录 · $name（共 ${accounts.size} 个账号）· 点一下管理"
                            else "已登录 · $name · 点一下管理"
                        }
                        ArrowPreference(
                            title = item.label,
                            summary = summary,
                            startAction = {
                                Image(
                                    painter = painterResource(item.logoRes),
                                    contentDescription = item.label,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            },
                            onClick = {
                                onOpenLogin(LoginTarget.Netdisk(item.key, openManageFirst = accounts.isNotEmpty()))
                            },
                        )
                    }
                }
            }

            item { SmallTitle(text = "代码托管与扩展平台登录（GitHub / CNB / Gitee / 城通）") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    TokenLoginItems.forEach { item ->
                        val token = remember(loginRevision, item.key) {
                            PlatformTokenStore.get(context.applicationContext, item.key)
                        }
                        val summary = if (token != null) {
                            "已保存令牌（${PlatformTokenStore.maskToken(token)}）· 点按验证、更换或退出登录"
                        } else {
                            "未登录 · 点一下使用访问令牌登录（公开内容也可免登录直接解析）"
                        }
                        ArrowPreference(
                            title = item.label,
                            summary = summary,
                            startAction = {
                                Image(
                                    painter = painterResource(item.logoRes),
                                    contentDescription = item.label,
                                    colorFilter = platformLogoColorFilter(item.logoRes),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            },
                            onClick = {
                                onOpenLogin(LoginTarget.Token(item.key))
                            },
                        )
                    }
                }
            }

            item { SmallTitle(text = "视频平台账号（B站 / 抖音等，登录后画质更好）") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    VideoPlatform.entries.forEach { platform ->
                        val acc = videoLoginState[platform]
                        val summary = when {
                            acc != null -> {
                                val name = acc.remark.ifBlank { acc.nickname }.ifBlank { "已登录账号" }
                                "已登录 · $name · 点一下管理"
                            }
                            platform.loginUrl.isBlank() -> "该平台可直接匿名解析 · 也可手动填 Cookie"
                            else -> "未登录 · 点一下登录，高清画质解析更稳定"
                        }
                        ArrowPreference(
                            title = platform.displayName,
                            summary = summary,
                            startAction = {
                                Image(
                                    painter = painterResource(platform.logoRes()),
                                    contentDescription = platform.displayName,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            },
                            onClick = {
                                onOpenLogin(LoginTarget.Video(platform, openManageFirst = acc != null))
                            },
                        )
                    }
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
                        title = "各平台线程支持说明",
                        summary = "哪些平台支持多线程、哪些有限制或不支持（点开查看详情）",
                        onClick = { showThreadSupportDialog = true },
                    )
                    SwitchPreference(
                        checked = slideshowBgm,
                        onCheckedChange = {
                            settings.slideshowBgmEnabled = it
                            revision++
                        },
                        title = "图文合成视频带背景音乐",
                        summary = "抖音 / 快手 / TikTok 图文合成轮播视频时混入作品原声；结果页也能临时切换",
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
                    ArrowPreference(
                        title = "保存位置",
                        summary = "/storage/emulated/0/Download/糯糯/",
                        onClick = { },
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
                        title = "想对用户说的话",
                        summary = "刘雨欣：我的故事、心里的话，还有想对你说的真心话",
                        startAction = { SettingIcon(MiuixIcons.Symbol.ContactsBook) },
                        onClick = { showAuthorWords = true },
                    )
                    ArrowPreference(
                        title = "QQ 交流群",
                        summary = "群 1：${io.github.moirania.nuonuoparse.ui.dialogs.AuthorContacts.GROUP1} · 群 2：${io.github.moirania.nuonuoparse.ui.dialogs.AuthorContacts.GROUP2}",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Community) },
                        onClick = { showQq = true },
                    )
                    ArrowPreference(
                        title = "请作者喝杯奶茶",
                        summary = "完全自愿，不打赏也不影响任何功能",
                        startAction = { SettingIcon(MiuixIcons.Symbol.Gift) },
                        onClick = { showDonation = true },
                    )
                    ArrowPreference(
                        title = "开源许可",
                        summary = "YunX · link-downloader · yt-dlp · Miuix · Maple Mono · Media3",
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
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    // ---------- 弹窗 ----------
    ThemeDialog(
        show = showThemeDialog,
        darkMode = darkMode,
        onDarkModeChange = onDarkModeChange,
        themePreset = themePreset,
        customThemeColor = customThemeColor,
        customThemeStyle = customThemeStyle,
        themeImagePath = themeImagePath,
        onAppearanceChange = onAppearanceChange,
        onDismiss = { showThemeDialog = false },
    )
    FontDialog(
        show = showFontDialog,
        customFontPath = customFontPath,
        customFontName = customFontName,
        onFontChange = onFontChange,
        onDismiss = { showFontDialog = false },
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

    ThreadSupportDialog(show = showThreadSupportDialog, onDismiss = { showThreadSupportDialog = false })
    HelpDialog(show = showHelp, onDismiss = { showHelp = false })
    CookieManageDialog(show = showCookieDialog, onDismiss = { showCookieDialog = false })
    KernelUpdateDialog(show = showKernelDialog, onDismiss = { showKernelDialog = false })
    ChoiceDialog(
        show = showQualityDialog,
        title = "通用引擎清晰度偏好",
        summary = "解析出多个清晰度时优先排哪个；App 端流式格式仍按完整列表展示",
        options = listOf("自动最高画质" to "默认", "1080P" to "", "720P" to "", "480P" to "", "360P" to ""),
        selectedIndex = when (appPrefs.preferredMaxHeight) {
            1080 -> 1
            720 -> 2
            480 -> 3
            360 -> 4
            else -> 0
        },
        onSelect = { idx ->
            appPrefs.preferredMaxHeight = when (idx) {
                1 -> 1080
                2 -> 720
                3 -> 480
                4 -> 360
                else -> 0
            }
            revision++
        },
        onDismiss = { showQualityDialog = false },
    )
    AuthorWordsDialog(show = showAuthorWords, onDismiss = { showAuthorWords = false })
    QqGroupDialog(show = showQq, onDismiss = { showQq = false })
    DonationDialog(show = showDonation, onDismiss = { showDonation = false })
    LicensesDialog(show = showLicenses, onDismiss = { showLicenses = false })
    AboutDialog(show = showAbout, onDismiss = { showAbout = false })
}

@Composable
private fun ThreadSupportDialog(show: Boolean, onDismiss: () -> Unit) {
    OverlayDialog(
        show = show,
        title = "各平台线程支持说明",
        summary = "下载线程档位只对内置分片下载器生效，各平台限制不同",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = DownloadThreadSupport.DETAIL,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            TextButton(
                text = "知道了",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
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

/* ------------------------------------------------------------------ */
/* 主题弹窗：预设 + 自定义颜色 + 图片取色                              */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeDialog(
    show: Boolean,
    darkMode: Int,
    onDarkModeChange: (Int) -> Unit,
    themePreset: String,
    customThemeColor: Int,
    customThemeStyle: String,
    themeImagePath: String?,
    onAppearanceChange: (preset: String, color: Int, style: String, imagePath: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toastText by remember { mutableStateOf<String?>(null) }

    val hsv = remember(customThemeColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(customThemeColor, it) }
    }
    var hue by remember(customThemeColor) { mutableFloatStateOf(hsv[0]) }
    val currentColor = Color.hsv(hue.coerceIn(0f, 360f), 0.62f, 0.94f)

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "theme").apply { mkdirs() }
                    val dest = File(dir, "theme_image_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("无法读取图片")
                    val bitmap = BitmapFactory.decodeFile(dest.absolutePath) ?: error("图片解码失败")
                    val color = extractThemeColor(bitmap)
                    dest.absolutePath to color
                }
            }
            result.fold(
                onSuccess = { (path, color) ->
                    onAppearanceChange(PRESET_CUSTOM, color, customThemeStyle, path)
                    val newHsv = FloatArray(3).also { AndroidColor.colorToHSV(color, it) }
                    hue = newHsv[0]
                    toastText = "已经从图片里取色，主题已切换为自定义"
                },
                onFailure = { toastText = "图片读取失败：${it.message ?: "请换一张图片试试"}" },
            )
        }
    }

    OverlayDialog(
        show = show,
        title = "主题与外观",
        summary = "挑一个喜欢的颜色，或者导入一张图片自动取色",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("深浅模式", style = MiuixTheme.textStyles.subtitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("跟随系统", "浅色", "深色").forEachIndexed { index, label ->
                    val selected = darkMode == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.surfaceContainerHigh,
                            )
                            .clickable { onDarkModeChange(index) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.footnote1,
                            color = if (selected) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                }
            }

            Text("主题预设（共 ${ThemePresets.size} 套）", style = MiuixTheme.textStyles.subtitle)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (rowIdx in 0 until (ThemePresets.size + 4) / 5) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (colIdx in 0 until 5) {
                            val presetIndex = rowIdx * 5 + colIdx
                            val preset = ThemePresets.getOrNull(presetIndex)
                            if (preset == null) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val selected = themePreset == preset.id
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MiuixTheme.colorScheme.primary
                                            else MiuixTheme.colorScheme.dividerLine,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable {
                                            onAppearanceChange(preset.id, customThemeColor, customThemeStyle, null)
                                        }
                                        .padding(vertical = 7.dp, horizontal = 1.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(preset.seedColor),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = preset.name,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = if (selected) MiuixTheme.colorScheme.primary
                                        else MiuixTheme.colorScheme.onSurfaceSecondary,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text("自定义主题", style = MiuixTheme.textStyles.subtitle)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(currentColor)
                        .border(1.dp, MiuixTheme.colorScheme.dividerLine, CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "拖动色相滑块调整主题色",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                    Slider(
                        value = hue,
                        onValueChange = { value ->
                            hue = value
                            onAppearanceChange(PRESET_CUSTOM, currentColor.toArgb(), customThemeStyle, themeImagePath)
                        },
                        valueRange = 0f..360f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeStyleOptions.forEach { (style, label) ->
                    val selected = themePreset == PRESET_CUSTOM && customThemeStyle == style.name
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.surfaceContainerHigh,
                            )
                            .clickable {
                                onAppearanceChange(PRESET_CUSTOM, currentColor.toArgb(), style.name, themeImagePath)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.footnote2,
                            color = if (selected) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "导入主题图片",
                    onClick = { runCatching { imagePicker.launch("image/*") } },
                    modifier = Modifier.weight(1f),
                )
                if (themeImagePath != null) {
                    TextButton(
                        text = "移除图片",
                        onClick = {
                            runCatching { File(themeImagePath).delete() }
                            onAppearanceChange(PRESET_CUSTOM, currentColor.toArgb(), customThemeStyle, null)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (themeImagePath != null) {
                val preview = remember(themeImagePath) {
                    runCatching { BitmapFactory.decodeFile(themeImagePath)?.asImageBitmap() }.getOrNull()
                }
                if (preview != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            bitmap = preview,
                            contentDescription = "主题图片",
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "当前主题颜色取自这张图片",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                }
            }
            if (toastText != null) {
                Text(
                    text = toastText.orEmpty(),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("完成", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

/** 从图片里挑一个适合当主题色的颜色：按色相分桶，取饱和度和亮度权重最高的那一桶。 */
private fun extractThemeColor(bitmap: android.graphics.Bitmap): Int {
    val size = 48
    val scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, size, size, true)
    val pixels = IntArray(size * size)
    scaled.getPixels(pixels, 0, size, 0, 0, size, size)
    if (scaled !== bitmap) scaled.recycle()

    val binWeight = FloatArray(36)
    val binR = FloatArray(36)
    val binG = FloatArray(36)
    val binB = FloatArray(36)
    val hsv = FloatArray(3)
    var fallbackWeight = 0f
    var fallbackR = 0f
    var fallbackG = 0f
    var fallbackB = 0f

    for (pixel in pixels) {
        val alpha = AndroidColor.alpha(pixel)
        if (alpha < 128) continue
        AndroidColor.colorToHSV(pixel, hsv)
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]
        if (v < 0.12f) continue
        // 接近白色 / 灰色的像素不参与主题色，避免整张图取出来是浅灰
        if (s < 0.12f || v < 0.18f) continue
        val weight = s * (0.4f + 0.6f * v)
        val bin = ((h / 10f).toInt()).coerceIn(0, 35)
        binWeight[bin] += weight
        binR[bin] += AndroidColor.red(pixel) * weight
        binG[bin] += AndroidColor.green(pixel) * weight
        binB[bin] += AndroidColor.blue(pixel) * weight
        fallbackWeight += weight
        fallbackR += AndroidColor.red(pixel) * weight
        fallbackG += AndroidColor.green(pixel) * weight
        fallbackB += AndroidColor.blue(pixel) * weight
    }

    var bestBin = -1
    var bestWeight = 0f
    for (i in binWeight.indices) {
        if (binWeight[i] > bestWeight) {
            bestWeight = binWeight[i]
            bestBin = i
        }
    }

    val r: Float
    val g: Float
    val b: Float
    if (bestBin >= 0 && bestWeight > 0f) {
        r = binR[bestBin] / bestWeight
        g = binG[bestBin] / bestWeight
        b = binB[bestBin] / bestWeight
    } else if (fallbackWeight > 0f) {
        r = fallbackR / fallbackWeight
        g = fallbackG / fallbackWeight
        b = fallbackB / fallbackWeight
    } else {
        return 0xFFF2B705.toInt()
    }

    val picked = AndroidColor.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
    AndroidColor.colorToHSV(picked, hsv)
    // 保证取出来的颜色足够鲜明，生成的主题不会发灰
    val s = hsv[1].coerceIn(0.55f, 0.85f)
    val v = hsv[2].coerceIn(0.62f, 0.95f)
    return Color.hsv(hsv[0], s, v).toArgb()
}

/* ------------------------------------------------------------------ */
/* 字体弹窗：导入 ttf / otf 替换全局字体                                */
/* ------------------------------------------------------------------ */

@Composable
private fun FontDialog(
    show: Boolean,
    customFontPath: String?,
    customFontName: String?,
    onFontChange: (path: String?, name: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }

    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val displayName = queryDisplayName(context, uri) ?: "自定义字体"
                    val dir = File(context.filesDir, "fonts").apply { mkdirs() }
                    val temp = File(dir, "importing_font.tmp")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        temp.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("无法读取字体文件")
                    if (!isValidFontFile(temp)) {
                        temp.delete()
                        error("这不是可用的字体文件，请选择 .ttf 或 .otf 字体")
                    }
                    val dest = File(dir, "custom_font.ttf")
                    if (dest.exists()) dest.delete()
                    if (!temp.renameTo(dest)) {
                        temp.copyTo(dest, overwrite = true)
                        temp.delete()
                    }
                    dest.absolutePath to displayName
                }
            }
            result.fold(
                onSuccess = { (path, name) ->
                    onFontChange(path, name)
                    message = "已应用字体：$name"
                },
                onFailure = { message = it.message ?: "字体导入失败" },
            )
        }
    }

    OverlayDialog(
        show = show,
        title = "自定义字体",
        summary = "导入 ttf / otf 字体文件，替换整个软件的默认字体",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "当前字体：${customFontName?.takeIf { it.isNotBlank() } ?: DEFAULT_FONT_LABEL}",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = "糯糯默认使用 Maple Mono CN 等宽字体（内置常用汉字与符号子集，体积更小巧）。你也可以从手机里选一个 .ttf 或 .otf 字体文件，应用会把它复制到私有目录并立即全局生效。字体只在本机使用，不会上传。",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            if (message != null) {
                Text(
                    text = message.orEmpty(),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            Button(
                onClick = {
                    message = null
                    runCatching { fontPicker.launch(arrayOf("*/*")) }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("选择字体文件", style = MiuixTheme.textStyles.button)
            }
            if (!customFontPath.isNullOrBlank()) {
                TextButton(
                    text = "恢复默认字体",
                    onClick = {
                        runCatching { File(customFontPath).delete() }
                        onFontChange(null, null)
                        message = "已恢复默认字体"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TextButton(
                text = "关闭",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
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
