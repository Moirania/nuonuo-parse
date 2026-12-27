/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yunx.app.data.db.AppDatabase
import com.yunx.app.data.db.MultiAccountEntity
import com.yunx.app.data.db.VideoAccountEntity
import com.yunx.app.data.network.BaiduApi
import com.yunx.app.data.network.C139Api
import com.yunx.app.data.network.C139DeviceInfo
import com.yunx.app.data.network.GuangYaApi
import com.yunx.app.data.network.ILanzouApi
import com.yunx.app.data.network.LanzouApi
import com.yunx.app.data.network.Pan115Api
import com.yunx.app.data.network.Pan123Api
import com.yunx.app.data.network.QuarkApi
import com.yunx.app.data.network.UCApi
import com.yunx.app.data.network.XunleiApi
import com.yunx.app.data.network.video.VideoPlatform
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.data.repository.AccountDirectory
import com.yunx.app.data.repository.BaiduAccountRepository
import com.yunx.app.data.repository.C139AccountRepository
import com.yunx.app.data.repository.GuangYaAccountRepository
import com.yunx.app.data.repository.ILanzouAccountRepository
import com.yunx.app.data.repository.LanzouAccountRepository
import com.yunx.app.data.repository.Pan115AccountRepository
import com.yunx.app.data.repository.Pan123AccountRepository
import com.yunx.app.data.repository.QuarkAccountRepository
import com.yunx.app.data.repository.UCAccountRepository
import com.yunx.app.data.repository.XunleiAccountRepository
import com.yunx.app.ui.login.BaiduLoginScreen
import com.yunx.app.ui.login.C139LoginScreen
import com.yunx.app.ui.login.GuangYaLoginScreen
import com.yunx.app.ui.login.ILanzouLoginScreen
import com.yunx.app.ui.login.LanzouLoginScreen
import com.yunx.app.ui.login.Pan115LoginScreen
import com.yunx.app.ui.login.Pan123LoginScreen
import com.yunx.app.ui.login.QuarkLoginScreen
import com.yunx.app.ui.login.UCLoginScreen
import com.yunx.app.ui.login.VideoLoginScreen
import com.yunx.app.ui.login.XunleiLoginScreen
import com.yunx.app.ui.login.XunleiVerifyWebViewScreen
import com.yunx.app.ui.login.XunleiWebLoginScreen
import com.yunx.app.ui.items.logoRes
import com.yunx.app.ui.SnackbarController
import com.yunx.app.ui.viewmodel.BaiduAccountViewModel
import com.yunx.app.ui.viewmodel.C139AccountViewModel
import com.yunx.app.ui.viewmodel.GuangYaAccountViewModel
import com.yunx.app.ui.viewmodel.ILanzouAccountViewModel
import com.yunx.app.ui.viewmodel.LanzouAccountViewModel
import com.yunx.app.ui.viewmodel.MultiAccountViewModel
import com.yunx.app.ui.viewmodel.Pan115AccountViewModel
import com.yunx.app.ui.viewmodel.Pan123AccountViewModel
import com.yunx.app.ui.viewmodel.QuarkAccountViewModel
import com.yunx.app.ui.viewmodel.UCAccountViewModel
import com.yunx.app.ui.viewmodel.VideoAccountViewModel
import com.yunx.app.ui.viewmodel.XunleiAccountViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberMultiAccountViewModel(): MultiAccountViewModel {
    val context = LocalContext.current.applicationContext
    val factory = remember { MultiAccountViewModel.Factory(AccountDirectory(AppDatabase.get(context))) }
    return viewModel(factory = factory)
}

@Composable
fun rememberVideoAccountViewModel(): VideoAccountViewModel {
    val context = LocalContext.current.applicationContext
    val factory = remember(context) { VideoAccountViewModel.Factory(context) }
    return viewModel(factory = factory)
}

/**
 * 登录承载页：内部完全使用 YunX 原项目的登录页源码与 ViewModel。
 * - 未登录 / 从解析页跳转：直接展示 YunX 原版登录页（扫码、网页登录、手动 Cookie、账号密码等）。
 * - 已登录且从设置页进入：先展示账号管理页（设主账号 / 备注 / 退出 / 添加账号），可进入原版登录页添加新账号。
 */
@Composable
fun YunxLoginHost(target: LoginTarget, onClose: () -> Unit) {
    BackHandler { onClose() }
    MiuixMaterialThemeBridge {
        Box(modifier = Modifier.fillMaxSize()) {
            when (target) {
                is LoginTarget.Netdisk -> NetdiskLoginHost(target, onClose)
                is LoginTarget.Video -> VideoLoginHost(target, onClose)
            }
            // 兜底 Snackbar 宿主：原版登录页内部会注册自己的宿主并自动置顶接管提示
            com.yunx.app.ui.GlobalSnackbarHost()
        }
    }
}

@Composable
internal fun MiuixMaterialThemeBridge(content: @Composable () -> Unit) {
    val m = MiuixTheme.colorScheme
    val dark = (m.background.red + m.background.green + m.background.blue) < 1.5f
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = m.primary,
        onPrimary = m.onPrimary,
        primaryContainer = m.primaryContainer,
        onPrimaryContainer = m.onPrimaryContainer,
        secondaryContainer = m.tertiaryContainer,
        onSecondaryContainer = m.onTertiaryContainer,
        tertiaryContainer = m.tertiaryContainer,
        onTertiaryContainer = m.onTertiaryContainer,
        background = m.background,
        onBackground = m.onBackground,
        surface = m.surface,
        onSurface = m.onSurface,
        surfaceVariant = m.surfaceVariant,
        onSurfaceVariant = m.onSurfaceVariantSummary,
        surfaceContainer = m.surfaceContainer,
        surfaceContainerLow = m.background,
        surfaceContainerHigh = m.surfaceContainerHigh,
        surfaceContainerHighest = m.surfaceContainerHighest,
        outlineVariant = m.dividerLine,
        error = m.error,
    )
    val miuixFont = MiuixTheme.textStyles.body2.fontFamily
    val materialTypography = remember(miuixFont) {
        val b = Typography()
        b.copy(
            displayLarge = b.displayLarge.copy(fontFamily = miuixFont),
            displayMedium = b.displayMedium.copy(fontFamily = miuixFont),
            displaySmall = b.displaySmall.copy(fontFamily = miuixFont),
            headlineLarge = b.headlineLarge.copy(fontFamily = miuixFont),
            headlineMedium = b.headlineMedium.copy(fontFamily = miuixFont),
            headlineSmall = b.headlineSmall.copy(fontFamily = miuixFont),
            titleLarge = b.titleLarge.copy(fontFamily = miuixFont),
            titleMedium = b.titleMedium.copy(fontFamily = miuixFont),
            titleSmall = b.titleSmall.copy(fontFamily = miuixFont),
            bodyLarge = b.bodyLarge.copy(fontFamily = miuixFont),
            bodyMedium = b.bodyMedium.copy(fontFamily = miuixFont),
            bodySmall = b.bodySmall.copy(fontFamily = miuixFont),
            labelLarge = b.labelLarge.copy(fontFamily = miuixFont),
            labelMedium = b.labelMedium.copy(fontFamily = miuixFont),
            labelSmall = b.labelSmall.copy(fontFamily = miuixFont),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = materialTypography, content = content)
}

@Composable
private fun NetdiskLoginHost(target: LoginTarget.Netdisk, onClose: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val db = remember { AppDatabase.get(context) }
    val settings = remember { SettingsRepository(context) }
    val multiVm = rememberMultiAccountViewModel()
    val platformKey = target.platform
    val accounts by remember(platformKey) { multiVm.accountsOf(platformKey) }.collectAsState(initial = emptyList())

    var page by remember(target) { mutableStateOf(if (target.openManageFirst) "manage" else "login") }
    var renameTarget by remember { mutableStateOf<MultiAccountEntity?>(null) }

    val label = netdiskLoginLabel(platformKey)

    if (page == "manage") {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = "$label · 账号管理",
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = rememberMiuixBackIcon(),
                                contentDescription = "返回",
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item { SmallTitle(text = "已登录账号（${accounts.size}）") }
                if (accounts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp),
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Text(
                                text = "还没有登录账号。点下面的按钮进入官方网页或扫码登录，凭证只会保存在本机。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                items(accounts, key = { it.id }) { acc ->
                    NetdiskAccountCard(
                        acc = acc,
                        onSetPrimary = { multiVm.setPrimary(platformKey, acc.id) },
                        onRename = { renameTarget = acc },
                        onRemove = { multiVm.remove(platformKey, acc.id) },
                    )
                }
                item {
                    Button(
                        onClick = {
                            multiVm.prepareAddAccount()
                            page = "login"
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(if (accounts.isEmpty()) "登录 $label" else "添加新账号 / 重新登录", style = MiuixTheme.textStyles.button)
                    }
                    Text(
                        text = "多账号说明：「主账号」用于解析转存等单一身份操作；添加账号前会自动清理网页残留 Cookie，避免把旧账号重复存一遍。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    } else {
        // 按平台分别组合 YunX 原版登录页，并正确处理各平台 cancelAddAccount 生命周期
        when (platformKey) {
            "quark" -> {
                val repo = remember { QuarkAccountRepository(db.quarkAccountDao(), QuarkApi()) }
                val vm: QuarkAccountViewModel = viewModel(factory = QuarkAccountViewModel.Factory(repo))
                QuarkLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "uc" -> {
                val repo = remember { UCAccountRepository(db.ucAccountDao(), UCApi()) }
                val vm: UCAccountViewModel = viewModel(factory = UCAccountViewModel.Factory(repo))
                UCLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "xunlei" -> {
                val repo = remember { XunleiAccountRepository(db.xunleiAccountDao(), XunleiApi()) }
                val vm: XunleiAccountViewModel = viewModel(factory = XunleiAccountViewModel.Factory(repo))
                XunleiLoginFlow(
                    vm = vm,
                    onExit = { if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "baidu" -> {
                val repo = remember {
                    BaiduAccountRepository(db.baiduAccountDao(), BaiduApi(downloadModeProvider = { settings.baiduDownloadMode }))
                }
                val vm: BaiduAccountViewModel = viewModel(factory = BaiduAccountViewModel.Factory(repo))
                BaiduLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "c139" -> {
                val repo = remember { C139AccountRepository(db.c139AccountDao()) }
                val vm: C139AccountViewModel = viewModel(factory = C139AccountViewModel.Factory(repo))
                C139LoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "pan123" -> {
                val repo = remember { Pan123AccountRepository(db.pan123AccountDao(), Pan123Api()) }
                val vm: Pan123AccountViewModel = viewModel(factory = Pan123AccountViewModel.Factory(repo))
                Pan123LoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "pan115" -> {
                val repo = remember { Pan115AccountRepository(db.pan115AccountDao(), Pan115Api()) }
                val vm: Pan115AccountViewModel = viewModel(factory = Pan115AccountViewModel.Factory(repo))
                Pan115LoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "guangya" -> {
                val guangyaApi = remember { GuangYaApi() }
                val repo = remember { GuangYaAccountRepository(db.guangyaAccountDao(), guangyaApi) }
                guangyaApi.deviceIdProvider = { repo.cachedDeviceId() }
                val vm: GuangYaAccountViewModel = viewModel(factory = GuangYaAccountViewModel.Factory(repo))
                GuangYaLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "ilanzou" -> {
                val repo = remember { ILanzouAccountRepository(db.ilanzouAccountDao(), ILanzouApi()) }
                val vm: ILanzouAccountViewModel = viewModel(factory = ILanzouAccountViewModel.Factory(repo))
                ILanzouLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            "lanzou" -> {
                val repo = remember { LanzouAccountRepository(db.lanzouAccountDao(), LanzouApi()) }
                val vm: LanzouAccountViewModel = viewModel(factory = LanzouAccountViewModel.Factory(repo))
                LanzouLoginScreen(
                    viewModel = vm,
                    onBack = { vm.cancelAddAccount(); if (accounts.isNotEmpty()) page = "manage" else onClose() },
                    onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
                )
            }
            else -> {
                androidx.compose.runtime.LaunchedEffect(Unit) { onClose() }
            }
        }
    }

    val editing = renameTarget
    if (editing != null) {
        var remark by remember(editing.id) { mutableStateOf(editing.remark.ifBlank { editing.nickname }) }
        OverlayDialog(
            show = true,
            title = "修改备注",
            summary = "给自己看的名字，方便区分多个账号",
            onDismissRequest = { renameTarget = null },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = "备注名",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(
                        text = "取消",
                        onClick = { renameTarget = null },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    Button(
                        onClick = {
                            multiVm.rename(platformKey, editing.id, remark)
                            renameTarget = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("保存", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
private fun XunleiLoginFlow(
    vm: XunleiAccountViewModel,
    onExit: () -> Unit,
    onSaved: () -> Unit,
) {
    var sub by remember { mutableStateOf("main") }
    var verifyUrl by remember { mutableStateOf("") }
    var verifyDeviceId by remember { mutableStateOf("") }

    when (sub) {
        "web" -> XunleiWebLoginScreen(
            viewModel = vm,
            onBack = { sub = "main" },
            onSaved = onSaved,
        )
        "verify" -> XunleiVerifyWebViewScreen(
            verifyUrl = verifyUrl,
            deviceId = verifyDeviceId,
            onResult = { success, _ ->
                sub = "main"
                if (success) {
                    SnackbarController.show("验证完成，正在重新登录…")
                    vm.retryLoginAfterVerify()
                } else {
                    SnackbarController.show("还没完成验证，可以换网页登录或再试一次")
                }
            },
            onBack = { sub = "main" },
        )
        else -> XunleiLoginScreen(
            viewModel = vm,
            onBack = { vm.cancelAddAccount(); onExit() },
            onSaved = onSaved,
            onVerify = { url, deviceId ->
                verifyUrl = url
                verifyDeviceId = deviceId
                sub = "verify"
            },
            onWebLogin = { sub = "web" },
        )
    }
}

@Composable
private fun NetdiskAccountCard(
    acc: MultiAccountEntity,
    onSetPrimary: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val displayName = acc.remark.ifBlank { acc.nickname.ifBlank { "已登录账号" } }
    val timeText = remember(acc.updatedAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(acc.updatedAt))
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp),
        insideMargin = PaddingValues(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayName,
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (acc.isPrimary) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "主账号",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "更新时间 $timeText",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    text = if (acc.isPrimary) "已是主账号" else "设为主账号",
                    onClick = onSetPrimary,
                    enabled = !acc.isPrimary,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "改备注",
                    onClick = onRename,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "退出",
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun VideoLoginHost(target: LoginTarget.Video, onClose: () -> Unit) {
    val platform = target.platform
    val vm = rememberVideoAccountViewModel()
    val loginState by vm.loginState.collectAsState()
    val accountsState by vm.accounts.collectAsState()
    val accounts = remember(accountsState, platform) { accountsState.filter { it.platform == platform.name } }

    var page by remember(target) { mutableStateOf(if (target.openManageFirst) "manage" else "login") }
    var newAccount by remember { mutableStateOf(false) }
    var renameAcc by remember { mutableStateOf<VideoAccountEntity?>(null) }

    if (page == "manage") {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = "${platform.displayName} · 账号管理",
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = rememberMiuixBackIcon(),
                                contentDescription = "返回",
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item { SmallTitle(text = "已登录账号（${accounts.size}）") }
                items(accounts, key = { it.id }) { acc: VideoAccountEntity ->
                    NetdiskAccountCard(
                        acc = acc,
                        onSetPrimary = { vm.setPrimary(platform, acc.id) },
                        onRename = { renameAcc = acc },
                        onRemove = { vm.remove(acc.id) },
                    )
                }
                item {
                    Button(
                        onClick = { newAccount = true; page = "login" },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("添加新账号 / 重新登录", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    } else {
        VideoLoginScreen(
            platform = platform,
            viewModel = vm,
            newAccount = newAccount || (target.openManageFirst && accounts.isNotEmpty()),
            onBack = { if (accounts.isNotEmpty() && target.openManageFirst) page = "manage" else onClose() },
            onSaved = { if (target.openManageFirst || accounts.isNotEmpty()) page = "manage" else onClose() },
        )
    }

    val editing = renameAcc
    if (editing != null) {
        var remark by remember(editing.id) { mutableStateOf(editing.remark.ifBlank { editing.nickname }) }
        OverlayDialog(
            show = true,
            title = "修改备注",
            summary = "给自己看的名字，方便区分多个账号",
            onDismissRequest = { renameAcc = null },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = "备注名",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(
                        text = "取消",
                        onClick = { renameAcc = null },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    Button(
                        onClick = {
                            vm.updateRemark(editing.id, remark)
                            renameAcc = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("保存", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberMiuixBackIcon(): androidx.compose.ui.graphics.vector.ImageVector {
    return top.yukonga.miuix.kmp.icon.MiuixIcons.Symbol.ChevronBackward.let {
        io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon(it)
    }
}
