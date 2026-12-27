/*
 * 糯糯（NuoNuo）- GitHub / CNB / Gitee / 城通 访问令牌登录页
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.yunx.app.data.network.PlatformTokenStore
import com.yunx.app.data.network.TokenValidateResult
import io.github.moirania.nuonuoparse.ui.components.platformLogoColorFilter
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import kotlinx.coroutines.launch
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

private data class TokenPlatformGuide(
    val platformKey: String,
    val displayName: String,
    val logoRes: Int,
    val createUrl: String,
    val createButtonText: String,
    val intro: String,
    val tips: String,
)

private fun guideOf(key: String, logoRes: Int): TokenPlatformGuide = when (key) {
    PlatformTokenStore.PLATFORM_CNB -> TokenPlatformGuide(
        platformKey = key,
        displayName = "CNB（cnb.cool）",
        logoRes = logoRes,
        createUrl = "https://cnb.cool/profile/token/create",
        createButtonText = "打开 CNB 令牌创建页",
        intro = "粘贴 CNB 访问令牌后，请求 api.cnb.cool / cnb.cool 时会携带 Authorization: Bearer 请求头，可访问授权范围内的仓库并提升接口可用额度。",
        tips = "在创建页按最小权限勾选只读仓库权限即可。公开仓库不登录也能直接解析；令牌只保存在手机本地，不会上传。",
    )
    PlatformTokenStore.PLATFORM_GITEE -> TokenPlatformGuide(
        platformKey = key,
        displayName = "Gitee",
        logoRes = logoRes,
        createUrl = "https://gitee.com/profile/personal_access_tokens",
        createButtonText = "打开 Gitee 私人令牌页",
        intro = "粘贴 Gitee 私人令牌（Personal Access Token）。配置后目录与仓库接口优先走官方 api/v5，可避免匿名接口在当前网络出口被限流（403 Rate Limit）。",
        tips = "公开仓库的目录、单文件 raw 与 Release 附件不登录也能直接解析（走网页公开接口）。令牌只保存在手机本地。",
    )
    PlatformTokenStore.PLATFORM_CTFILE -> TokenPlatformGuide(
        platformKey = key,
        displayName = "城通网盘",
        logoRes = logoRes,
        createUrl = "https://www.ctfile.com/login",
        createButtonText = "打开城通网页登录页",
        intro = "粘贴城通登录会话的 session_token，请求城通接口时会作为登录态携带，用于解析或下载要求登录才能查看的分享。",
        tips = "获取方法：在电脑或手机浏览器登录 ctfile.com 后打开开发者工具 → Application（应用）→ Local Storage，复制名为 session_token 的值。普通公开分享不登录也可直接解析。",
    )
    else -> TokenPlatformGuide(
        platformKey = PlatformTokenStore.PLATFORM_GITHUB,
        displayName = "GitHub",
        logoRes = logoRes,
        createUrl = "https://github.com/settings/tokens/new",
        createButtonText = "打开 GitHub 令牌创建页",
        intro = "粘贴 GitHub Personal Access Token（PAT）。公开仓库的解析接口匿名限额为每小时 60 次，登录后提升到每小时 5000 次，也可访问你授权了权限的私有仓库。",
        tips = "经典 PAT 只看公开仓库勾 public_repo 即可，需要私有仓库再勾 repo。公开仓库不登录也能解析；令牌只保存在手机本地。",
    )
}

@Composable
fun TokenLoginHost(target: LoginTarget.Token, onClose: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val item = TokenLoginItems.firstOrNull { it.key == target.platformKey }
        ?: TokenLoginItems.first()
    val guide = remember(target.platformKey, item.logoRes) { guideOf(item.key, item.logoRes) }

    var savedToken by remember(target.platformKey) { mutableStateOf(PlatformTokenStore.get(appContext, target.platformKey)) }
    var tokenInput by remember(target.platformKey) { mutableStateOf("") }
    var showPlain by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { toast("无法打开浏览器，请手动访问：$url") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = "${guide.displayName} 登录",
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item { SmallTitle(text = "当前状态") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(guide.logoRes),
                            contentDescription = guide.displayName,
                            colorFilter = platformLogoColorFilter(guide.logoRes),
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = if (savedToken != null) "已保存访问令牌" else "未配置令牌",
                                style = MiuixTheme.textStyles.subtitle,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (savedToken != null) "令牌：${PlatformTokenStore.maskToken(savedToken)}" else "公开内容可免登录解析；配置令牌后体验更稳",
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (savedToken != null) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                    Text(
                        text = guide.intro,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        text = guide.tips,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            item { SmallTitle(text = "粘贴令牌") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                ) {
                    TextField(
                        value = tokenInput,
                        onValueChange = {
                            tokenInput = it
                            errorMsg = null
                            infoMsg = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = if (guide.platformKey == PlatformTokenStore.PLATFORM_CTFILE) "session_token" else "访问令牌（Token）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        enabled = !loading,
                        visualTransformation = if (showPlain) VisualTransformation.None else PasswordVisualTransformation(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            text = if (showPlain) "隐藏输入" else "显示输入",
                            onClick = { showPlain = !showPlain },
                            enabled = !loading,
                        )
                        TextButton(
                            text = "从剪贴板粘贴",
                            onClick = {
                                val text = clipboard?.getText()?.text.orEmpty().trim()
                                if (text.isEmpty()) {
                                    toast("剪贴板为空")
                                } else {
                                    tokenInput = PlatformTokenStore.normalizeToken(text)
                                    errorMsg = null
                                }
                            },
                            enabled = !loading,
                        )
                    }
                    Button(
                        onClick = {
                            if (loading) return@Button
                            val raw = tokenInput
                            if (raw.isBlank()) {
                                errorMsg = "请先粘贴令牌"
                                return@Button
                            }
                            loading = true
                            errorMsg = null
                            infoMsg = null
                            scope.launch {
                                when (val r = PlatformTokenStore.validateToken(target.platformKey, raw)) {
                                    is TokenValidateResult.Success -> {
                                        val clean = PlatformTokenStore.normalizeToken(raw)
                                        PlatformTokenStore.set(appContext, target.platformKey, clean)
                                        savedToken = clean
                                        tokenInput = ""
                                        infoMsg = "验证通过，已保存令牌（${r.accountLabel}）"
                                    }
                                    is TokenValidateResult.Failure -> {
                                        errorMsg = r.message
                                    }
                                }
                                loading = false
                            }
                        },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(if (loading) "正在联网验证…" else "验证并保存", style = MiuixTheme.textStyles.button)
                    }
                    TextButton(
                        text = guide.createButtonText,
                        onClick = { openUrl(guide.createUrl) },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                    if (savedToken != null) {
                        TextButton(
                            text = "退出登录（清除本机令牌）",
                            onClick = { confirmClear = true },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    errorMsg?.let {
                        Text(
                            text = it,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    infoMsg?.let {
                        Text(
                            text = it,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Text(
                        text = "安全说明：令牌仅保存在应用私有 SharedPreferences 中，输入与验证过程不写入日志；只有请求对应平台官方接口时才会携带。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }

    OverlayDialog(
        show = confirmClear,
        title = "清除令牌？",
        summary = "只会删除本机保存的该令牌，不影响你在平台官网的账号",
        onDismissRequest = { confirmClear = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    PlatformTokenStore.set(appContext, target.platformKey, null)
                    savedToken = null
                    tokenInput = ""
                    infoMsg = "已清除本机令牌"
                    confirmClear = false
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("确认清除", style = MiuixTheme.textStyles.button) }
            TextButton(text = "取消", onClick = { confirmClear = false }, modifier = Modifier.fillMaxWidth())
        }
    }
}
