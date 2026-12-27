/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yunx.app.data.db.AppDatabase
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.ui.SnackbarController
import com.yunx.app.ui.viewmodel.DownloadViewModel
import com.yunx.app.ui.viewmodel.ResolveViewModel
import io.github.moirania.nuonuoparse.AppEvents
import io.github.moirania.nuonuoparse.AppPrefs
import io.github.moirania.nuonuoparse.AppTab
import io.github.moirania.nuonuoparse.ui.dialogs.AntiResaleDialog
import io.github.moirania.nuonuoparse.ui.downloads.DownloadsScreen
import io.github.moirania.nuonuoparse.ui.parse.ParseScreen
import io.github.moirania.nuonuoparse.ui.settings.SettingsScreen
import io.github.moirania.nuonuoparse.ui.theme.NuonuoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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

    NuonuoTheme(darkMode = darkMode) {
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
        val historyDao = remember { AppDatabase.get(context).historyDao() }
        val history by remember { historyDao.observeAll() }.collectAsState(initial = emptyList())
        val scope = androidx.compose.runtime.rememberCoroutineScope()

        var tab by rememberSaveable { mutableStateOf(AppTab.PARSE) }
        var inputText by rememberSaveable { mutableStateOf("") }
        var pendingSharedText by remember { mutableStateOf<String?>(null) }
        var showAntiResale by remember { mutableStateOf(!prefs.antiResaleAccepted) }
        val snackbarHostState = remember { SnackbarHostState() }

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

        val parseIcon = remember { MiuixIcons.Symbol.Link.toImageVector() }
        val downloadIcon = remember { MiuixIcons.Symbol.Download.toImageVector() }
        val settingsIcon = remember { MiuixIcons.Symbol.Settings.toImageVector() }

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
                when (tab) {
                    AppTab.PARSE -> ParseScreen(
                        viewModel = resolveViewModel,
                        inputText = inputText,
                        onInputTextChange = { inputText = it },
                        sharedText = pendingSharedText,
                        onSharedTextConsumed = { pendingSharedText = null },
                        history = history,
                        onDeleteHistory = { entry -> scope.launch(Dispatchers.IO) { historyDao.delete(entry.id) } },
                        onClearHistory = { scope.launch(Dispatchers.IO) { historyDao.clear() } },
                        onOpenDownloads = { tab = AppTab.DOWNLOADS },
                    )

                    AppTab.DOWNLOADS -> DownloadsScreen(viewModel = downloadViewModel)

                    AppTab.SETTINGS -> SettingsScreen(
                        darkMode = darkMode,
                        onDarkModeChange = { mode ->
                            darkMode = mode
                            prefs.darkMode = mode
                        },
                        onShowAntiResale = { showAntiResale = true },
                    )
                }

                // 必须放在 Scaffold 内容里：OverlayDialog 依赖 Scaffold 提供的弹窗宿主
                AntiResaleDialog(
                    show = showAntiResale,
                    onDismiss = {
                        prefs.antiResaleAccepted = true
                        showAntiResale = false
                    },
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
