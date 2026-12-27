/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yunx.app.data.network.BaiduConstants
import com.yunx.app.data.network.C139Constants
import com.yunx.app.data.network.Pan115Constants
import com.yunx.app.data.network.Pan123Constants
import com.yunx.app.data.network.QuarkConstants
import com.yunx.app.data.network.UCConstants
import com.yunx.app.data.network.XunleiWebCredential
import io.github.moirania.nuonuoparse.ui.components.rememberSymbolIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.URLDecoder
import kotlin.coroutines.resume

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginScreen(
    platform: LoginPlatform,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var showManual by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var showTutorial by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val isWebMode = platform.mode == LoginMode.WEB_COOKIE ||
        platform.mode == LoginMode.WEB_PAN123 ||
        platform.mode == LoginMode.WEB_XUNLEI

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val webView = remember(platform) {
        if (!isWebMode) return@remember null
        WebView(context).apply webViewApply@ {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (platform == LoginPlatform.XUNLEI) {
                settings.userAgentString = XunleiWebCredential.DESKTOP_UA
                XunleiWebCredential.applyDesktopClientHints(settings)
            }
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(this@webViewApply, true)
            }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isLoading = true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                    if (platform == LoginPlatform.XUNLEI) {
                        view?.evaluateJavascript(XunleiWebCredential.DESKTOP_RENDER_FIX_JS, null)
                    }
                }

                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    if (platform == LoginPlatform.XUNLEI) {
                        return !XunleiWebCredential.isTrustedUrl(url)
                    }
                    return false
                }
            }
            webChromeClient = WebChromeClient()
            loadUrl(platform.loginUrl)
        }
    }
    DisposableEffect(webView) {
        onDispose { webView?.destroy() }
    }

    suspend fun currentCredential(): String {
        return when (platform) {
            LoginPlatform.QUARK ->
                CookieManager.getInstance().getCookie(QuarkConstants.COOKIE_DOMAIN).orEmpty()

            LoginPlatform.UC ->
                CookieManager.getInstance().getCookie(UCConstants.COOKIE_DOMAIN).orEmpty()

            LoginPlatform.BAIDU ->
                BaiduConstants.extractCookies { CookieManager.getInstance().getCookie(it) }

            LoginPlatform.C139 ->
                C139Constants.extractCookies { CookieManager.getInstance().getCookie(it) }

            LoginPlatform.PAN115 ->
                Pan115Constants.extractCookies { CookieManager.getInstance().getCookie(it) }

            LoginPlatform.PAN123 -> {
                val view = webView ?: return ""
                val script = "(function(){try{var v=localStorage.getItem('${Pan123Constants.LOCAL_STORAGE_TOKEN_KEY}');" +
                    "return v?encodeURIComponent(v):''}catch(e){return ''}})()"
                val raw = view.evalString(script)
                if (raw.isBlank()) "" else runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
            }

            LoginPlatform.XUNLEI -> {
                val view = webView ?: return ""
                val raw = view.evalString(XunleiWebCredential.READ_SCRIPT)
                if (raw.isBlank()) "" else runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
            }

            else -> ""
        }
    }

    fun saveFromWeb() {
        if (isSaving) return
        scope.launch {
            isSaving = true
            statusText = null
            val credential = runCatching { currentCredential() }.getOrDefault("")
            if (credential.isBlank()) {
                isSaving = false
                statusText = "还没有检测到登录状态，请先在下面的网页里完成登录"
                toast("还没有检测到登录状态")
                return@launch
            }
            val saved = withContext(Dispatchers.IO) {
                runCatching { AccountLoginManager.saveCredential(platform, credential) }.getOrDefault(false)
            }
            isSaving = false
            if (saved) {
                CookieManager.getInstance().flush()
                toast("登录成功")
                onSaved()
            } else {
                statusText = "登录信息校验没有通过，请确认已经登录成功，或者稍后再试"
                toast("保存失败，请确认已经登录成功")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        TopAppBar(
            title = "${platform.label}登录",
            navigationIcon = {
                IconButton(onClick = { if (!isSaving) onBack() }) {
                    Icon(
                        imageVector = rememberSymbolIcon(MiuixIcons.Symbol.ChevronBackward),
                        contentDescription = "返回",
                    )
                }
            },
            actions = {
                if (isWebMode) {
                    IconButton(onClick = { if (!isSaving) showManual = !showManual }) {
                        Icon(
                            imageVector = rememberSymbolIcon(MiuixIcons.Symbol.Paste),
                            contentDescription = "手动粘贴登录信息",
                        )
                    }
                    TextButton(
                        text = if (isSaving) "保存中…" else "保存登录",
                        onClick = { saveFromWeb() },
                        enabled = !isSaving,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(platform.logoRes),
                contentDescription = platform.label,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = "登录信息只保存在本机，用于解析和下载时保持登录态",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(8.dp))

        AnimatedVisibility(visible = showTutorial) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
                insideMargin = PaddingValues(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    platform.tutorial.forEach { line ->
                        Text(
                            text = line,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                    TextButton(
                        text = "知道了",
                        onClick = { showTutorial = false },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }

        if (statusText != null) {
            Text(
                text = statusText.orEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                showManual && isWebMode -> ManualCredentialPanel(
                    hint = platform.manualHint,
                    value = manualInput,
                    onValueChange = { manualInput = it },
                    saving = isSaving,
                    onCancel = { showManual = false },
                    onSave = {
                        if (isSaving) return@ManualCredentialPanel
                        val value = manualInput.trim()
                        if (value.isEmpty()) {
                            toast("先把登录信息粘贴进来")
                            return@ManualCredentialPanel
                        }
                        scope.launch {
                            isSaving = true
                            val saved = withContext(Dispatchers.IO) {
                                runCatching { AccountLoginManager.saveCredential(platform, value) }.getOrDefault(false)
                            }
                            isSaving = false
                            if (saved) {
                                toast("登录成功")
                                onSaved()
                            } else {
                                statusText = "粘贴的登录信息无效或已过期，请重新登录后再试"
                                toast("保存失败")
                            }
                        }
                    },
                )

                isWebMode -> {
                    AndroidView(
                        factory = { webView!! },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                platform.mode == LoginMode.PASSWORD || platform.mode == LoginMode.GUANGYA ->
                    AccountForm(
                        platform = platform,
                        onError = { statusText = it },
                        onSaved = onSaved,
                    )
            }
        }
    }
}

@Composable
private fun ManualCredentialPanel(
    hint: String,
    value: String,
    onValueChange: (String) -> Unit,
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "手动粘贴登录信息",
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = hint,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(12.dp),
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                label = hint,
                useLabelAsPlaceholder = true,
                minLines = 5,
                maxLines = 10,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(
                text = "返回网页登录",
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                enabled = !saving,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            Button(
                onClick = onSave,
                modifier = Modifier.weight(1f),
                enabled = !saving,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(if (saving) "保存中…" else "保存登录", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun AccountForm(
    platform: LoginPlatform,
    onError: (String) -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (platform.mode == LoginMode.PASSWORD) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(12.dp),
            ) {
                TextField(
                    value = account,
                    onValueChange = { account = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "账号",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "密码",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    if (loading) return@Button
                    if (account.isBlank() || password.isBlank()) {
                        error = "账号和密码都要填"
                        return@Button
                    }
                    scope.launch {
                        loading = true
                        error = null
                        val result = withContext(Dispatchers.IO) {
                            runCatching { AccountLoginManager.loginWithPassword(platform, account, password) }
                                .getOrElse { Result.failure(it) }
                        }
                        loading = false
                        if (result.isSuccess) {
                            Toast.makeText(context, "登录成功", Toast.LENGTH_SHORT).show()
                            onSaved()
                        } else {
                            val msg = result.exceptionOrNull()?.message ?: "登录失败，请检查账号密码"
                            error = msg
                            onError(msg)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !loading,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(if (loading) "登录中…" else "登录", style = MiuixTheme.textStyles.button)
            }
        }
    } else {
        GuangYaForm(onError = onError, onSaved = onSaved)
    }
}

@Composable
private fun GuangYaForm(
    onError: (String) -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var smsMode by remember { mutableStateOf(false) }
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf("") }
    var isUser by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000L)
            countdown -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                text = "密码登录",
                onClick = { smsMode = false; error = null },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = "短信验证码登录",
                onClick = { smsMode = true; error = null },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(12.dp),
        ) {
            if (!smsMode) {
                TextField(
                    value = account,
                    onValueChange = { account = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "手机号",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "密码",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            } else {
                TextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "手机号",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TextField(
                            value = code,
                            onValueChange = { code = it; error = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = "验证码",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                        )
                    }
                    TextButton(
                        text = when {
                            sending -> "发送中…"
                            countdown > 0 -> "${countdown}s"
                            else -> "获取验证码"
                        },
                        onClick = {
                            if (sending || countdown > 0) return@TextButton
                            if (phone.isBlank()) {
                                error = "先填手机号"
                                return@TextButton
                            }
                            scope.launch {
                                sending = true
                                error = null
                                val result = withContext(Dispatchers.IO) {
                                    runCatching { AccountLoginManager.sendGuangYaSms(phone) }
                                        .getOrElse { Result.failure(it) }
                                }
                                sending = false
                                result.fold(
                                    onSuccess = { challenge ->
                                        verificationId = challenge.verificationId
                                        isUser = challenge.isUser
                                        countdown = 60
                                        Toast.makeText(context, "验证码已发送", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { e ->
                                        error = e.message ?: "验证码发送失败"
                                        onError(error.orEmpty())
                                    },
                                )
                            }
                        },
                        enabled = !sending && countdown == 0,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }

        if (error != null) {
            Text(
                text = error.orEmpty(),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                if (loading) return@Button
                scope.launch {
                    loading = true
                    error = null
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            if (!smsMode) {
                                AccountLoginManager.loginWithPassword(LoginPlatform.GUANGYA, account, password)
                            } else {
                                if (verificationId.isBlank()) {
                                    Result.failure(IllegalStateException("先点「获取验证码」"))
                                } else {
                                    AccountLoginManager.loginGuangYaSms(phone, verificationId, code, isUser)
                                }
                            }
                        }.getOrElse { Result.failure(it) }
                    }
                    loading = false
                    if (result.isSuccess) {
                        Toast.makeText(context, "登录成功", Toast.LENGTH_SHORT).show()
                        onSaved()
                    } else {
                        val msg = result.exceptionOrNull()?.message ?: "登录失败，请检查信息后重试"
                        error = msg
                        onError(msg)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(if (loading) "登录中…" else "登录", style = MiuixTheme.textStyles.button)
        }
    }
}

private suspend fun WebView.evalString(script: String): String = suspendCancellableCoroutine { cont ->
    evaluateJavascript(script) { raw ->
        if (cont.isActive) {
            val value = runCatching {
                if (raw == null || raw == "null") "" else JSONTokener(raw).nextValue()?.toString().orEmpty()
            }.getOrDefault("")
            cont.resume(value)
        }
    }
}
