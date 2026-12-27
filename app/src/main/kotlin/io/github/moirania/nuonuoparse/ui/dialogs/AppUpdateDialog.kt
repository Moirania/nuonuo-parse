/*
 * 糯糯（NuoNuo）- 应用更新弹窗
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.util.AppUpdateController
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppUpdateDialog(controller: AppUpdateController) {
    val pending = controller.availableUpdate
    val status = controller.statusMessage
    val downloading = controller.downloading

    OverlayDialog(
        show = controller.dialogVisible,
        title = if (pending != null) "发现新版本 ${pending.release.tagName}" else "软件更新",
        summary = if (pending != null) "当前 v${BuildConfig.VERSION_NAME} → ${pending.release.tagName}" else "当前版本 v${BuildConfig.VERSION_NAME}",
        onDismissRequest = { if (!downloading) controller.closeDialog() },
    ) {
        Column(
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pending != null) {
                HighlightedText(
                    text = "安装包下载后先核对 GitHub SHA-256 摘要，再核对签名证书是否与当前安装的一致，两项都通过才会交给手机安装器。直接覆盖安装即可，不要先卸载旧版（卸载会清掉登录账号和本地数据）。",
                    rules = listOf(
                        H("核对 GitHub SHA-256 摘要", HighlightTone.BLUE),
                        H("签名证书是否与当前安装的一致", HighlightTone.TEAL),
                        H("不要先卸载旧版", HighlightTone.CORAL),
                    ),
                )

                if (pending.apkAsset != null) {
                    Text(
                        text = "安装包：${pending.apkAsset.name}" +
                            if (pending.apkAsset.size > 0) "（${"%.1f".format(pending.apkAsset.size / 1024.0 / 1024.0)} MB）" else "",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Text("更新内容", style = MiuixTheme.textStyles.subtitle, color = MiuixTheme.colorScheme.onSurface)
                    SelectionContainer {
                        Text(
                            text = pending.release.body.ifBlank { "本次版本优化了稳定性与细节体验，建议更新。" },
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                if (downloading) {
                    LinearProgressIndicator(
                        progress = controller.downloadProgress,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "正在下载更新包… ${(controller.downloadProgress * 100).toInt()}%",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                    Button(
                        onClick = { controller.cancelDownload() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("取消下载", style = MiuixTheme.textStyles.button)
                    }
                } else {
                    status?.let {
                        HighlightedText(
                            text = it,
                            rules = listOf(
                                H("已自动删除", HighlightTone.CORAL),
                                H("SHA-256", HighlightTone.BLUE),
                                H("签名证书", HighlightTone.TEAL),
                                H("允许「糯糯」安装未知来源应用", HighlightTone.AMBER),
                            ),
                        )
                    }
                    when {
                        controller.downloadedApk != null -> {
                            Button(
                                onClick = { controller.installDownloadedApk() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                            ) {
                                Text("立即安装（校验已通过）", style = MiuixTheme.textStyles.button)
                            }
                            TextButton(
                                text = "重新下载安装包",
                                onClick = { controller.downloadAndInstall(useMirror = false) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                        else -> {
                            Button(
                                onClick = { controller.downloadAndInstall(useMirror = false) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                            ) {
                                Text("下载并安装", style = MiuixTheme.textStyles.button)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    text = "镜像加速下载",
                                    onClick = { controller.downloadAndInstall(useMirror = true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                                TextButton(
                                    text = "跳过此版本",
                                    onClick = { controller.skipCurrentVersion() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                        }
                    }
                }

                TextButton(
                    text = "打开 GitHub 发布页面",
                    onClick = { controller.openReleasePage() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            } else {
                HighlightedText(
                    text = status ?: if (controller.checking) "正在检查 GitHub 最新版本…" else "点击下面按钮检查最新版本。",
                    rules = listOf(
                        H("当前已是最新版本", HighlightTone.TEAL),
                        H("检查更新失败", HighlightTone.CORAL),
                        H("GitHub", HighlightTone.BLUE),
                    ),
                )
                Button(
                    onClick = { controller.check(manual = true) },
                    enabled = !controller.checking,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(if (controller.checking) "正在检查…" else "重新检查更新", style = MiuixTheme.textStyles.button)
                }
            }

            if (!downloading) {
                TextButton(
                    text = "关闭",
                    onClick = { controller.closeDialog() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
