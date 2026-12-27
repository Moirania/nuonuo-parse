/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.moirania.nuonuoparse.R
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ParagraphStyle
    @Composable get() = MiuixTheme.textStyles.body2

/** 弹窗底部的「关闭 + 主按钮」一行。 */
@Composable
private fun DialogButtons(
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            text = if (confirmText == null) "关闭" else "取消",
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
        if (confirmText != null && onConfirm != null) {
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(confirmText, style = MiuixTheme.textStyles.button)
            }
        }
    }
}

/** 开源免费 · 禁止倒卖提示。 */
@Composable
fun AntiResaleDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "开源免费 · 禁止倒卖",
        summary = "买来的，说明你被骗了",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "本软件为开源免费软件，禁止倒卖。\n\n软件全部功能永久免费，源代码公开在 GitHub，任何人都可以免费下载、使用和自行编译。如果你是通过付费购买、付费代装、付费「会员版」等任何形式拿到本软件的，说明你已经被骗了，请立刻联系卖家要求退款，并向平台举报。\n\n如果觉得好用，欢迎到 GitHub 点个 Star，或者请作者喝杯奶茶。你的支持是持续更新的动力。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("我知道了", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

/** 使用帮助。 */
@Composable
fun HelpDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "使用帮助",
        summary = "三步把链接变成文件",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("① 复制链接", style = MiuixTheme.textStyles.subtitle)
            Text(
                "在 App 或浏览器里点「分享 → 复制链接」，也可以直接复制地址栏网址。整段分享文案（带提取码、口令）直接粘贴就行，糯糯会自己把链接和提取码找出来。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("② 粘贴并解析", style = MiuixTheme.textStyles.subtitle)
            Text(
                "在「解析」页粘贴链接后点「解析一下」，也可以从系统分享面板直接选「糯糯」。支持夸克、UC、迅雷、百度、139、123、115、光鸭、蓝奏云、GitHub 等网盘与仓库链接，以及抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号等视频和图文链接。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("③ 下载", style = MiuixTheme.textStyles.subtitle)
            Text(
                "网盘链接解析出文件列表后，点文件右侧的下载按钮获取直链并加入下载队列；文件夹和视频结果可以「多选」或「全部下载」。下载进度在「下载」页查看，支持暂停、继续、断点续传和后台下载。\n\n未登录时，夸克、UC 仅部分文件可直接下载，其余网盘需要登录后才能取直链；视频解析中，小红书等平台需要登录态，解析失败时会有提示。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("小提示", style = MiuixTheme.textStyles.subtitle)
            Text(
                "· 解析记录会保存在首页「最近解析」，点一下就能重新解析。\n· 下载线程数、并发任务数、限速等可以在「设置 → 下载」里调整。\n· 本软件仅供个人学习与备份使用，请勿用于侵犯他人权益或违反当地法律法规的用途。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** 关于。 */
@Composable
fun AboutDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    OverlayDialog(
        show = show,
        title = "关于糯糯",
        summary = "NuoNuo · ${io.github.moirania.nuonuoparse.BuildConfig.VERSION_NAME}",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon),
                contentDescription = "糯糯",
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
            Text(
                text = "NuoNuo（糯糯）",
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = "版本 ${io.github.moirania.nuonuoparse.BuildConfig.VERSION_NAME}（${io.github.moirania.nuonuoparse.BuildConfig.VERSION_CODE}）",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Text(
                text = "一只呆萌的链接解析下载器。把分享链接丢进来，剩下的交给糯糯。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("开源致谢", style = MiuixTheme.textStyles.subtitle)
                Text(
                    "· YunX（云析）— CYQawa\n  解析与下载引擎（AGPL-3.0）\n· link-downloader — MoyerZhang-Claude\n  平台清单与产品思路参考（GPL-3.0）\n· Miuix — compose-miuix-ui contributors\n  HyperOS 风格 Compose 组件库（Apache-2.0）\n· Sarasa Gothic / Sarasa Mono SC — 更纱黑体\n  界面字体（SIL OFL 1.1）",
                    style = ParagraphStyle,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("许可协议", style = MiuixTheme.textStyles.subtitle)
                Text(
                    "糯糯是开源软件，以 GNU Affero 通用公共许可证 v3.0（AGPL-3.0）发布。你可以自由使用、修改和分发，但必须保留同样的开源许可并公开修改后的源代码。",
                    style = ParagraphStyle,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
            Text(
                text = "github.com/Moirania/nuonuo-parse",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    
                    .clickable {
                        runCatching { uriHandler.openUri("https://github.com/Moirania/nuonuo-parse") }
                    },
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** QQ 交流群二维码。 */
@Composable
fun QqGroupDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "QQ 交流群",
        summary = "扫码加入，一起催更和交流用法",
        onDismissRequest = onDismiss,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.qq_group_qr),
                contentDescription = "QQ 交流群二维码",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
            Text(
                text = "用手机 QQ 扫一扫，或在 QQ 里保存图片后从相册识别。群内仅供交流使用，请勿发布违规内容。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
            )
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** 请作者喝奶茶（赞赏码）。 */
@Composable
fun DonationDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "请作者喝杯奶茶",
        summary = "打赏完全自愿，不影响任何功能",
        onDismissRequest = onDismiss,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.donation_qr),
                contentDescription = "赞赏码",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
            Text(
                text = "糯糯会一直免费开源。如果它帮到了你，可以用微信扫一扫请作者喝杯奶茶；不打赏也完全不影响使用。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
            )
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** 开源许可。 */
@Composable
fun LicensesDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "开源许可",
        summary = "糯糯站在这些开源项目的肩膀上",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("糯糯（NuoNuo）", style = MiuixTheme.textStyles.subtitle)
            Text(
                "Copyright (C) 2026 Moirania\nSPDX-License-Identifier: AGPL-3.0-or-later\n\n本程序是自由软件：你可以依据自由软件基金会发布的 GNU Affero 通用公共许可证第 3 版（或你选择的任何更新版本）条款重新分发和/或修改它。本程序按「现状」提供，不附带任何明示或暗示的担保。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("YunX（云析）", style = MiuixTheme.textStyles.subtitle)
            Text(
                "Copyright (C) 2026 CYQawa\nGNU Affero General Public License v3.0\nhttps://github.com/CYQawa/YunX\n\n解析与下载引擎（网盘、视频解析、分片下载、Gopeed 内核桥接等）来自 YunX，糯糯在其基础上更换了界面与部分功能。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("link-downloader（链接解析下载器）", style = MiuixTheme.textStyles.subtitle)
            Text(
                "Copyright (C) MoyerZhang-Claude 及贡献者\nGNU General Public License v3.0\nhttps://github.com/MoyerZhang-Claude/link-downloader\n\n产品形态、平台支持清单与使用文档参考了该项目。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("Miuix", style = MiuixTheme.textStyles.subtitle)
            Text(
                "Copyright 2025, compose-miuix-ui contributors\nApache License 2.0\nhttps://github.com/compose-miuix-ui/miuix\n\nHyperOS 风格 Compose 组件库，糯糯的设置页与界面组件基于它构建。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("Sarasa Gothic（更纱黑体）", style = MiuixTheme.textStyles.subtitle)
            Text(
                "Copyright (C) 2015-2026 Renzhi Li (aka. Belleve Invis)\nSIL Open Font License 1.1\nhttps://github.com/be5invis/Sarasa-Gothic\n\n界面使用 Sarasa Mono SC Regular 字体。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text("其他第三方库", style = MiuixTheme.textStyles.subtitle)
            Text(
                "AndroidX / Jetpack Compose（Apache-2.0）、OkHttp（Apache-2.0）、Room（Apache-2.0）、kotlinx.coroutines（Apache-2.0）、kotlinx.serialization（Apache-2.0）等。完整许可文本见源代码仓库中的 LICENSES 目录。",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}
