/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yunx.app.data.db.AppDatabase
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.ui.SnackbarController
import com.yunx.app.ui.preview.MediaPreviewScreen
import com.yunx.app.ui.preview.PreviewLauncher
import com.yunx.app.ui.theme.ThemeController
import com.yunx.app.ui.viewmodel.DownloadViewModel
import com.yunx.app.ui.viewmodel.ResolveViewModel
import com.yunx.app.util.StorageDirs
import io.github.moirania.nuonuoparse.AppEvents
import io.github.moirania.nuonuoparse.AppPrefs
import io.github.moirania.nuonuoparse.AppTab
import io.github.moirania.nuonuoparse.ui.dialogs.AntiResaleDialog
import io.github.moirania.nuonuoparse.ui.dialogs.AppUpdateDialog
import io.github.moirania.nuonuoparse.ui.downloads.DownloadsScreen
import io.github.moirania.nuonuoparse.ui.login.LoginTarget
import io.github.moirania.nuonuoparse.ui.login.YunxLoginHost
import io.github.moirania.nuonuoparse.ui.login.MiuixMaterialThemeBridge
import io.github.moirania.nuonuoparse.ui.parse.ParseScreen
import io.github.moirania.nuonuoparse.ui.parse.YtDlpController
import io.github.moirania.nuonuoparse.ui.settings.SettingsScreen
import io.github.moirania.nuonuoparse.ui.theme.NuonuoTheme
import io.github.moirania.nuonuoparse.util.ClipboardLink
import io.github.moirania.nuonuoparse.util.ClipboardLinkDetector
import io.github.moirania.nuonuoparse.util.StoragePermissionGate
import io.github.moirania.nuonuoparse.util.AppUpdateController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }
    var darkMode by remember { mutableIntStateOf(prefs.darkMode) }
    var themePreset by remember { mutableStateOf(prefs.themePreset) }
    var customThemeColor by remember { mutableIntStateOf(prefs.customThemeColor) }
    var customThemeStyle by remember { mutableStateOf(prefs.customThemeStyle) }
    var themeImagePath by remember { mutableStateOf(prefs.themeImagePath) }
    var customFontPath by remember { mutableStateOf(prefs.customFontPath) }
    var customFontName by remember { mutableStateOf(prefs.customFontName) }

    NuonuoTheme(
        darkMode = darkMode,
        themePreset = themePreset,
        customThemeColor = customThemeColor,
        customThemeStyle = customThemeStyle,
        fontPath = customFontPath,
    ) {
        // 状态栏 / 导航栏图标颜色跟随 App 内选择的深浅色，而不是系统深浅色
        val view = LocalView.current
        val dark = when (darkMode) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        }
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }

        val resolveViewModel: ResolveViewModel = viewModel(
            factory = remember { ResolveViewModel.Factory.createDefault(context) },
        )
        val downloadViewModel: DownloadViewModel = viewModel(
            factory = remember { DownloadViewModel.Factory(DownloadManagerHolder.get(context)) },
        )
        val ytDlpController = remember { YtDlpController(context) }
        val historyDao = remember { AppDatabase.get(context).historyDao() }
        val history by remember { historyDao.observeAll() }.collectAsState(initial = emptyList())
        val scope = rememberCoroutineScope()

        var tab by rememberSaveable { mutableStateOf(AppTab.PARSE) }
        var inputText by rememberSaveable { mutableStateOf("") }
        var pendingSharedText by remember { mutableStateOf<String?>(null) }
        var showAntiResale by remember { mutableStateOf(!prefs.antiResaleAccepted) }
        var clipboardLink by remember { mutableStateOf<ClipboardLink?>(null) }
        var loginTarget by remember { mutableStateOf<LoginTarget?>(null) }
        var loginRevision by remember { mutableIntStateOf(0) }
        val snackbarHostState = remember { SnackbarHostState() }
        val appUpdateController = remember { AppUpdateController(context) }
        var lastBackPressedAt by remember { mutableLongStateOf(0L) }
        val previewRequest by PreviewLauncher.request.collectAsState()

        LaunchedEffect(Unit) {
            ThemeController.init(context)
            delay(1800)
            appUpdateController.check(manual = false)
        }

        // 通知点击 / 外部入口切换 Tab
        LaunchedEffect(Unit) {
            AppEvents.openTab.collect { target ->
                if (target != null) {
                    tab = target
                    AppEvents.openTab.value = null
                }
            }
        }
        // 系统分享进来的文本
        LaunchedEffect(Unit) {
            AppEvents.sharedText.collect { text ->
                if (!text.isNullOrBlank()) {
                    pendingSharedText = text
                    tab = AppTab.PARSE
                    AppEvents.sharedText.value = null
                }
            }
        }
        // 引擎层提示 → Miuix Snackbar
        LaunchedEffect(Unit) {
            SnackbarController.events.collect { event ->
                if (event != null) {
                    snackbarHostState.showSnackbar(event.second)
                }
            }
        }
        // 下载保存前的存储权限（Android 9-），以及尽量提前建好 Download/糯糯 文件夹
        val storagePermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted -> StoragePermissionGate.onResult(granted) }
        DisposableEffect(Unit) {
            StoragePermissionGate.request = {
                runCatching { storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) }
            }
            onDispose { StoragePermissionGate.request = null }
        }
        LaunchedEffect(Unit) {
            DownloadManagerHolder.get(context).storagePermissionProvider = {
                StoragePermissionGate.ensure(context)
            }
            withContext(Dispatchers.IO) { runCatching { StorageDirs.ensureDefaultDir() } }
        }
        // Android 13+ 通知权限（后台下载进度通知需要）
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        // 剪贴板链接检测：每次回到前台读一次剪贴板，有链接就在解析页顶部提示
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val link = ClipboardLinkDetector.readFromClipboard(context)
                    if (link != null &&
                        link.url != prefs.dismissedClipboardLink &&
                        !inputText.contains(link.url)
                    ) {
                        clipboardLink = link
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val parseIcon = remember { MiuixIcons.Symbol.Link.toImageVector() }
        val downloadIcon = remember { MiuixIcons.Symbol.Download.toImageVector() }
        val settingsIcon = remember { MiuixIcons.Symbol.Settings.toImageVector() }

        // 全面屏手势返回分级：弹窗/预览/详情页由各自子组件优先消费；非首页 Tab 先切回解析页；在首页空闲时二次返回才退出并给出提示
        BackHandler(enabled = true) {
            when {
                tab != AppTab.PARSE -> tab = AppTab.PARSE
                else -> {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressedAt < 2000L) {
                        context.findActivity()?.finish()
                    } else {
                        lastBackPressedAt = now
                        android.widget.Toast.makeText(
                            context,
                            "再按一次退出糯糯（正在下载的任务会在后台继续）",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }

        loginTarget?.let { target ->
            YunxLoginHost(
                target = target,
                onClose = {
                    loginTarget = null
                    loginRevision++
                },
            )
            return@NuonuoTheme
        }

        // 在线预览页（与 YunX 同一套 MediaPreviewScreen：图片缩放翻页、ExoPlayer 流式播放、文本/Markdown 预览）
        if (previewRequest != null) {
            MiuixMaterialThemeBridge {
                MediaPreviewScreen(
                    request = previewRequest!!,
                    onClose = { PreviewLauncher.dismiss() },
                )
            }
            return@NuonuoTheme
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MiuixTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(state = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = tab == AppTab.PARSE,
                        onClick = { tab = AppTab.PARSE },
                        icon = parseIcon,
                        label = AppTab.PARSE.label,
                    )
                    NavigationBarItem(
                        selected = tab == AppTab.DOWNLOADS,
                        onClick = { tab = AppTab.DOWNLOADS },
                        icon = downloadIcon,
                        label = AppTab.DOWNLOADS.label,
                    )
                    NavigationBarItem(
                        selected = tab == AppTab.SETTINGS,
                        onClick = { tab = AppTab.SETTINGS },
                        icon = settingsIcon,
                        label = AppTab.SETTINGS.label,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val direction = if (forward) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 * direction }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -it / 8 * direction })
                    },
                    label = "tabContent",
                ) { targetTab ->
                    when (targetTab) {
                        AppTab.PARSE -> ParseScreen(
                            viewModel = resolveViewModel,
                            ytDlpController = ytDlpController,
                            inputText = inputText,
                            onInputTextChange = { inputText = it },
                            sharedText = pendingSharedText,
                            onSharedTextConsumed = { pendingSharedText = null },
                            clipboardLink = clipboardLink,
                            onClipboardPaste = { link ->
                                inputText = link.rawText
                                clipboardLink = null
                                prefs.dismissedClipboardLink = link.url
                            },
                            onClipboardDismiss = {
                                clipboardLink?.let { prefs.dismissedClipboardLink = it.url }
                                clipboardLink = null
                            },
                            history = history,
                            onDeleteHistory = { entry -> scope.launch(Dispatchers.IO) { historyDao.delete(entry.id) } },
                            onClearHistory = { scope.launch(Dispatchers.IO) { historyDao.clear() } },
                            onOpenDownloads = { tab = AppTab.DOWNLOADS },
                            onOpenLogin = { target ->
                                if (target != null) loginTarget = target else tab = AppTab.SETTINGS
                            },
                            updateController = appUpdateController,
                        )

                        AppTab.DOWNLOADS -> DownloadsScreen(viewModel = downloadViewModel)

                        AppTab.SETTINGS -> SettingsScreen(
                            darkMode = darkMode,
                            onDarkModeChange = { mode ->
                                darkMode = mode
                                prefs.darkMode = mode
                            },
                            themePreset = themePreset,
                            customThemeColor = customThemeColor,
                            customThemeStyle = customThemeStyle,
                            themeImagePath = themeImagePath,
                            customFontPath = customFontPath,
                            customFontName = customFontName,
                            onAppearanceChange = { preset, color, style, imagePath ->
                                themePreset = preset
                                customThemeColor = color
                                customThemeStyle = style
                                themeImagePath = imagePath
                                prefs.themePreset = preset
                                prefs.customThemeColor = color
                                prefs.customThemeStyle = style
                                prefs.themeImagePath = imagePath
                            },
                            onFontChange = { path, name ->
                                customFontPath = path
                                customFontName = name
                                prefs.customFontPath = path
                                prefs.customFontName = name
                            },
                            onShowAntiResale = { showAntiResale = true },
                            onOpenLogin = { target -> loginTarget = target },
                            loginRevision = loginRevision,
                            updateController = appUpdateController,
                        )
                    }
                }

                // 必须放在 Scaffold 内容里：OverlayDialog 依赖 Scaffold 提供的弹窗宿主
                AntiResaleDialog(
                    show = showAntiResale,
                    onDismiss = {
                        prefs.antiResaleAccepted = true
                        showAntiResale = false
                    },
                )
                AppUpdateDialog(controller = appUpdateController)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
