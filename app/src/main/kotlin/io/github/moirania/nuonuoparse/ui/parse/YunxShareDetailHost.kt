@file:OptIn(ExperimentalMaterial3Api::class)

/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.parse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.m3.Markdown
import com.yunx.app.R as EngineR
import com.yunx.app.data.db.AppDatabase
import com.yunx.app.data.download.DownloadManagerHolder
import com.yunx.app.data.network.BaiduApi
import com.yunx.app.data.network.C139Api
import com.yunx.app.data.network.GuangYaApi
import com.yunx.app.data.network.Pan115Api
import com.yunx.app.data.network.Pan123Api
import com.yunx.app.data.network.QuarkApi
import com.yunx.app.data.network.UCApi
import com.yunx.app.data.network.XunleiApi
import com.yunx.app.data.prefs.SettingsRepository
import com.yunx.app.data.repository.BaiduAccountRepository
import com.yunx.app.data.repository.C139AccountRepository
import com.yunx.app.data.repository.GuangYaAccountRepository
import com.yunx.app.data.repository.Pan115AccountRepository
import com.yunx.app.data.repository.Pan123AccountRepository
import com.yunx.app.data.repository.QuarkAccountRepository
import com.yunx.app.data.repository.UCAccountRepository
import com.yunx.app.data.repository.XunleiAccountRepository
import com.yunx.app.ui.GlobalSnackbarHost
import com.yunx.app.ui.SnackbarController
import com.yunx.app.ui.components.GitHubMarkdownImageTransformer
import com.yunx.app.ui.components.compactMarkdownTypography
import com.yunx.app.ui.resolve.DownloadLinkDialog
import com.yunx.app.ui.resolve.ShareDetailScreen
import com.yunx.app.ui.viewmodel.BaiduCloudViewModel
import com.yunx.app.ui.viewmodel.C139CloudViewModel
import com.yunx.app.ui.viewmodel.GuangYaCloudViewModel
import com.yunx.app.ui.viewmodel.Pan115CloudViewModel
import com.yunx.app.ui.viewmodel.Pan123CloudViewModel
import com.yunx.app.ui.viewmodel.QuarkCloudViewModel
import com.yunx.app.ui.viewmodel.ResolveViewModel
import com.yunx.app.ui.viewmodel.UCCoudViewModel
import com.yunx.app.ui.viewmodel.XunleiCloudViewModel
import io.github.moirania.nuonuoparse.ui.login.LoginTarget
import io.github.moirania.nuonuoparse.ui.login.MiuixMaterialThemeBridge
import io.github.moirania.nuonuoparse.ui.login.toNetdiskLoginKey
import kotlinx.coroutines.flow.map

/**
 * 承载 YunX 原版分享详情页 [ShareDetailScreen]（与 YunX 一模一样的网盘文件夹预览/转存/下载体验）：
 * 面包屑逐级进入与记忆滚动位置、当前目录搜索、多选批量下载/转存、原版文件操作面板、
 * 图片/视频/音频/文本在线预览、各大网盘转存目录选择弹窗、GitHub README 渲染与下拉刷新。
 */
@Composable
fun YunxShareDetailHost(
    viewModel: ResolveViewModel,
    session: com.yunx.app.data.network.model.ShareSession,
    files: List<com.yunx.app.data.network.model.ShareFile>,
    onOpenLogin: (LoginTarget) -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    val db = remember { AppDatabase.get(context) }
    val dm = remember { DownloadManagerHolder.get(context) }

    val quarkApi = remember { QuarkApi() }
    val quarkRepo = remember { QuarkAccountRepository(db.quarkAccountDao(), quarkApi) }
    val ucApi = remember { UCApi() }
    val ucRepo = remember { UCAccountRepository(db.ucAccountDao(), ucApi) }
    val xunleiApi = remember { XunleiApi() }
    val xunleiRepo = remember { XunleiAccountRepository(db.xunleiAccountDao(), xunleiApi) }
    val baiduApi = remember { BaiduApi() }
    val baiduRepo = remember { BaiduAccountRepository(db.baiduAccountDao(), baiduApi) }
    val c139Api = remember { C139Api() }
    val c139Repo = remember { C139AccountRepository(db.c139AccountDao()) }
    val pan123Api = remember { Pan123Api() }
    val pan123Repo = remember { Pan123AccountRepository(db.pan123AccountDao(), pan123Api) }
    val pan115Api = remember { Pan115Api() }
    val pan115Repo = remember { Pan115AccountRepository(db.pan115AccountDao(), pan115Api) }
    val guangyaApi = remember { GuangYaApi() }
    val guangyaRepo = remember { GuangYaAccountRepository(db.guangyaAccountDao(), guangyaApi) }

    val quarkCloudViewModel: QuarkCloudViewModel = viewModel(
        key = "yunx_quark_cloud",
        factory = QuarkCloudViewModel.Factory(
            quarkApi, { quarkRepo.getFreshCookie() }, dm,
            loginState = remember { quarkRepo.observeAccount().map { it != null } },
        ),
    )
    val ucCloudViewModel: UCCoudViewModel = viewModel(
        key = "yunx_uc_cloud",
        factory = UCCoudViewModel.Factory(
            ucApi, { ucRepo.getFreshCookie() }, dm,
            loginState = remember { ucRepo.observeAccount().map { it != null } },
        ),
    )
    val xunleiCloudViewModel: XunleiCloudViewModel = viewModel(
        key = "yunx_xunlei_cloud",
        factory = XunleiCloudViewModel.Factory(
            xunleiApi,
            { xunleiRepo.getAccount()?.accessToken },
            { xunleiRepo.getAccount()?.deviceId },
            { xunleiRepo.getAccount()?.captchaToken },
            dm,
            loginState = remember { xunleiRepo.observeAccount().map { it != null } },
        ),
    )
    val baiduCloudViewModel: BaiduCloudViewModel = viewModel(
        key = "yunx_baidu_cloud",
        factory = BaiduCloudViewModel.Factory(
            baiduApi, { baiduRepo.getAccount()?.cookie }, dm,
            loginState = remember { baiduRepo.observeAccount().map { it != null } },
        ),
    )
    val c139CloudViewModel: C139CloudViewModel = viewModel(
        key = "yunx_c139_cloud",
        factory = C139CloudViewModel.Factory(
            c139Api, { c139Repo.getAccount()?.cookie }, dm,
            loginState = remember { c139Repo.observeAccount().map { it != null } },
        ),
    )
    val pan123CloudViewModel: Pan123CloudViewModel = viewModel(
        key = "yunx_pan123_cloud",
        factory = Pan123CloudViewModel.Factory(
            pan123Api, { pan123Repo.getAccount()?.accessToken }, dm,
            loginState = remember { pan123Repo.observeAccount().map { it != null } },
        ),
    )
    val pan115CloudViewModel: Pan115CloudViewModel = viewModel(
        key = "yunx_pan115_cloud",
        factory = Pan115CloudViewModel.Factory(
            pan115Api, { pan115Repo.getAccount()?.cookie }, dm,
            loginState = remember { pan115Repo.observeAccount().map { it != null } },
        ),
    )
    val guangyaCloudViewModel: GuangYaCloudViewModel = viewModel(
        key = "yunx_guangya_cloud",
        factory = GuangYaCloudViewModel.Factory(
            guangyaApi, guangyaRepo, dm,
            loginState = remember { guangyaRepo.observeAccount().map { it != null } },
        ),
    )

    val listState = rememberLazyListState()
    val scrollPositions = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val loginKey = viewModel.sharePlatform.toNetdiskLoginKey()

    MiuixMaterialThemeBridge {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ShareDetailScreen(
                    session = session,
                    files = files,
                    viewModel = viewModel,
                    quarkCloudViewModel = quarkCloudViewModel,
                    xunleiCloudViewModel = xunleiCloudViewModel,
                    baiduCloudViewModel = baiduCloudViewModel,
                    c139CloudViewModel = c139CloudViewModel,
                    ucCloudViewModel = ucCloudViewModel,
                    pan123CloudViewModel = pan123CloudViewModel,
                    pan115CloudViewModel = pan115CloudViewModel,
                    guangyaCloudViewModel = guangyaCloudViewModel,
                    scrollBehavior = scrollBehavior,
                    listState = listState,
                    scrollPositions = scrollPositions,
                    onExit = { viewModel.backToInput() },
                    onBack = { viewModel.navigateBack() },
                    extraHeaderContent = when {
                        viewModel.githubAtRepoRoot && viewModel.githubParentFullName != null -> {
                            {
                                val parent = viewModel.githubParentFullName
                                TextButton(
                                    onClick = { viewModel.openGitHubParentRepo() },
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "forked from $parent",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        viewModel.isGuest && loginKey != null -> {
                            {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onOpenLogin(LoginTarget.Netdisk(loginKey, false))
                                        },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "未登录 · 点这里去登录${viewModel.sharePlatform.displayName}（登录后下载更稳）",
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                        else -> null
                    },
                    extraFooterContent = if (viewModel.githubAtRepoRoot) {
                        {
                            val md = viewModel.githubReadme
                            val owner = viewModel.githubRepoOwner
                            val repo = viewModel.githubRepoName
                            val branch = viewModel.githubDefaultBranch
                            if (!md.isNullOrBlank() && owner != null && repo != null && branch != null) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "README",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val isCnb = viewModel.sharePlatform == com.yunx.app.data.network.SharePlatform.CNB
                                    val isGitee = viewModel.sharePlatform == com.yunx.app.data.network.SharePlatform.GITEE
                                    val processed = remember(md, owner, repo, branch, isCnb, isGitee) {
                                        preprocessReadme(md, owner, repo, branch, isCnb, isGitee)
                                    }
                                    GitHubMarkdownImageTransformer.mirrorPrefix = if (isCnb || isGitee) {
                                        null
                                    } else {
                                        remember {
                                            SettingsRepository(context).githubMirrorPrefix?.ifBlank { null }
                                        }
                                    }
                                    Markdown(
                                        content = processed,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        typography = remember { compactMarkdownTypography() },
                                        imageTransformer = GitHubMarkdownImageTransformer,
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    },
                    fileBadge = if (viewModel.isRepoBrowsePlatform) {
                        { file ->
                            val label = viewModel.githubBadges[file.fid]
                            if (!label.isNullOrBlank()) GitHubDetailBadge(label)
                        }
                    } else {
                        null
                    },
                    onRefresh = if (viewModel.isRepoBrowsePlatform) {
                        { viewModel.refreshGitHubCurrentNode() }
                    } else {
                        null
                    },
                    refreshing = viewModel.githubRefreshing,
                )
                GlobalSnackbarHost()
            }
        }
    }
}

/**
 * YunX 原版下载直链弹窗（获取直链、复制、分享直链给别人、开始下载）与全局取链加载/错误提示。
 */
@Composable
fun YunxDownloadLinkDialogHost(viewModel: ResolveViewModel) {
    val link = viewModel.downloadLink
    val fetching = viewModel.isFetchingDownloadLink
    val downloadError = viewModel.downloadError

    LaunchedEffect(downloadError) {
        downloadError?.let {
            SnackbarController.show(it)
            viewModel.consumeDownloadError()
        }
    }

    MiuixMaterialThemeBridge {
        if (fetching && link == null) {
            AlertDialog(
                onDismissRequest = {},
                confirmButton = {},
                title = { Text("正在获取下载直链") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("正在向网盘服务器请求真实地址…", style = MaterialTheme.typography.bodyMedium)
                    }
                },
            )
        }
        if (link != null) {
            DownloadLinkDialog(
                link = link,
                onDownload = { viewModel.startDownload(link) },
                onDismiss = { viewModel.dismissDownloadDialog() },
            )
        }
    }
}

@Composable
private fun GitHubDetailBadge(label: String) {
    val latest = stringResource(EngineR.string.rs_badge_latest)
    val prerelease = stringResource(EngineR.string.rs_badge_prerelease)
    val draft = stringResource(EngineR.string.rs_badge_draft)
    val (bg, fg) = when (label) {
        latest -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        prerelease -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        draft -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Box(
        modifier = Modifier
            .background(bg, shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

private fun preprocessReadme(md: String, owner: String, repo: String, branch: String, isCnb: Boolean = false, isGitee: Boolean = false): String {
    // CNB / Gitee 时 owner 参数传入完整 repoPath（可含多级组织）
    val blobBase = when {
        isCnb -> "https://cnb.cool/$owner/-/blob/$branch/"
        isGitee -> "https://gitee.com/$owner/blob/$branch/"
        else -> "https://github.com/$owner/$repo/blob/$branch/"
    }
    val rawBase = when {
        isCnb -> "https://cnb.cool/$owner/-/git/raw/$branch/"
        isGitee -> "https://gitee.com/$owner/raw/$branch/"
        else -> "https://raw.githubusercontent.com/$owner/$repo/$branch/"
    }
    var out = Regex("""!\[([^]]*)]\(([^)]+)\)""").replace(md) { m ->
        val alt = m.groupValues[1]
        val url = m.groupValues[2].trim()
        "![$alt](${resolveReadmeRel(rawBase, url)})"
    }
    out = Regex("""(?<!!)\[([^]]+)]\(([^)]+)\)""").replace(out) { m ->
        val label = m.groupValues[1]
        val url = m.groupValues[2].trim()
        "[$label](${resolveReadmeRel(blobBase, url)})"
    }
    return out
}

private fun resolveReadmeRel(base: String, rel: String): String {
    if (rel.startsWith("http://") || rel.startsWith("https://") || rel.startsWith("mailto:")) return rel
    if (rel.contains('\\')) return rel
    return runCatching { java.net.URI(base).resolve(rel).toString() }.getOrDefault(base + rel)
}
