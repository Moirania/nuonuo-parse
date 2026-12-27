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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.R
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

object AuthorContacts {
    const val QQ = "3633190269"
    const val GROUP1 = "208181604"
    const val GROUP2 = "1128443365"
    const val GROUP1_URL =
        "https://qun.qq.com/universal-share/share?ac=1&authKey=zOJrmmo%2FzE1K%2FdeGQz5v0SzhcfIraN0njasykYJLjsZoWpJthKn%2FkjaTtWNmmOft&busi_data=eyJncm91cENvZGUiOiIyMDgxODE2MDQiLCJ0b2tlbiI6IkIvQk15WGxRT0VFbnQrMG1zdTlEZElzMUNHUmRPc1RxRTFESW9aNmNFU2NYNThhQzd6aEY0R2wwV1Y1SUNFZ3giLCJ1aW4iOiIzNjMzMTkwMjY5In0%3D&data=Nqk0X4wj4qeila0dpW0FBJqPHtYFCrngsZCsh3JpmPA9qgXQx95oql7JsD5IQL8few2cE7UhBMXnTfqG2xFAsg&svctype=4&tempid=h5_group_info"
    const val GROUP2_URL =
        "https://qun.qq.com/universal-share/share?ac=1&authKey=AfJxrsS8tJaiV3v7sT%2BmTeXb4aHP1QK6CQPU%2Fyf1XD58UK8Pyx3ZryGf%2FCOkOzeG&busi_data=eyJncm91cENvZGUiOiIxMTI4NDQzMzY1IiwidG9rZW4iOiJWN2N1RHlxdW1sb1B1NHFjNEVybHhjMGk4bld3LytkbnRHbDhRaVRTdDFWZDVBN3NLZzVXZlBuRFZVWCtrVkE1IiwidWluIjoiMzYzMzE5MDI2OSJ9&data=dQKAehMre-YYGd-d_p5qMzAiiGxGq1PL6sSr6xFFzZvu8OHdGb3vpvvKTLlKMVmJN_MzdAtpao57OxDl5ieKpA&svctype=4&tempid=h5_group_info"
}

private val ParagraphStyle
    @Composable get() = MiuixTheme.textStyles.body2

/** 把关键词标成醒目的主题色 + 淡底色 + 加粗，用来在声明和提示里突出重点。 */
@Composable
fun HighlightedText(
    text: String,
    keywords: List<String>,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = ParagraphStyle,
    color: Color = MiuixTheme.colorScheme.onSurfaceSecondary,
    textAlign: TextAlign? = null,
) {
    val primary = MiuixTheme.colorScheme.primary
    val highlightBg = primary.copy(alpha = 0.18f)
    val annotated = buildAnnotatedString {
        append(text)
        keywords.filter { it.isNotBlank() }.forEach { keyword ->
            var start = text.indexOf(keyword)
            while (start >= 0) {
                addStyle(
                    SpanStyle(color = primary, background = highlightBg, fontWeight = FontWeight.Bold),
                    start,
                    start + keyword.length,
                )
                start = text.indexOf(keyword, start + keyword.length)
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        textAlign = textAlign,
    )
}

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

/** 弹窗里的小号赞赏码。 */
@Composable
private fun SmallDonationBlock() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.donation_qr),
            contentDescription = "赞赏码",
            modifier = Modifier
                .size(148.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = "如果它真的帮到你了，可以扫码请我喝杯奶茶。完全自愿，不打赏也能用全部功能。",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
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
        Column(
            modifier = Modifier
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HighlightedText(
                text = "本软件是开源免费软件，禁止倒卖。全部功能永久免费，源代码公开在 GitHub，任何人都可以免费下载、使用和自行编译。",
                keywords = listOf("开源免费", "禁止倒卖", "永久免费", "源代码公开"),
            )
            HighlightedText(
                text = "如果你是通过付费购买、付费代装、付费「会员版」等任何形式拿到本软件的，说明你已经被骗了。请立刻联系卖家要求退款，并向平台举报。",
                keywords = listOf("已经被骗了", "立刻联系卖家要求退款", "向平台举报"),
            )
            HighlightedText(
                text = "如果你愿意支持我，可以到 GitHub 点个 Star，或者扫码请我喝杯奶茶。打赏完全自愿，不打赏也不影响任何功能。",
                keywords = listOf("完全自愿", "不影响任何功能"),
            )
            Spacer(Modifier.height(2.dp))
            SmallDonationBlock()
            Spacer(Modifier.height(2.dp))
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
        summary = "复制链接，粘贴，然后下载",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("① 复制链接", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "在 App 或浏览器里点「分享 → 复制链接」，也可以直接复制地址栏网址。整段分享文案（带提取码、口令）直接粘贴就行，糯糯会自己把链接和提取码找出来。",
                keywords = listOf("整段分享文案", "提取码"),
            )
            Text("② 粘贴并解析", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "打开糯糯时，如果剪贴板里有链接，解析页顶部会弹出提示，点「粘贴」就能填进去。也可以手动粘贴后点「解析一下」，或者从系统分享面板直接选「糯糯」。",
                keywords = listOf("剪贴板里有链接", "解析页顶部会弹出提示"),
            )
            HighlightedText(
                text = "网盘与 GitHub：夸克、UC、迅雷、百度、139 云盘、123 云盘、115 网盘、光鸭云盘、蓝奏云优享版、蓝奏云，以及 GitHub 仓库、Release 和代码文件。\n\n视频与图文：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号。\n\n更多网站：YouTube、X（推特）、TikTok、Instagram 等上千个站点由内置的 yt-dlp 引擎解析。",
                keywords = listOf("上千个站点", "yt-dlp"),
            )
            Text("③ 登录网盘账号", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "在「设置 → 账号与登录」里可以登录夸克、UC、迅雷、百度、139、123、115、光鸭、蓝奏云优享版和蓝奏云。登录后才能正常取直链下载；未登录时只能查看部分文件列表。",
                keywords = listOf("账号与登录", "登录后才能正常取直链下载"),
            )
            Text("④ 下载与保存位置", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "解析出文件列表后，点文件右侧的下载按钮加入下载队列；文件夹和视频结果可以「多选」或「全部下载」。下载进度在「下载」页查看，支持暂停、继续、断点续传和后台下载。\n\n下载的文件统一保存在 /storage/emulated/0/Download/糯糯/ 里，可以在系统文件管理器的「下载」里找到「糯糯」文件夹。",
                keywords = listOf("/storage/emulated/0/Download/糯糯/", "Download/糯糯"),
            )
            Text("小提示", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "· 解析记录会保存在首页「最近解析」，点一下就能重新解析。\n· 主题、字体、下载线程数、并发任务数、限速等可以在「设置」里调整。\n· 本软件仅供个人学习与备份使用，请勿用于侵犯他人权益或违反当地法律法规的用途。",
                keywords = listOf("主题、字体", "仅供个人学习与备份使用"),
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** 作者的话：写给使用者，也写给正在难受的人。 */
@Composable
fun AuthorWordsDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    OverlayDialog(
        show = show,
        title = "作者的话",
        summary = "有些话想认真和你说",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("关于我", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "我叫 Moirania，今年 16 岁，高二。按理说现在应该坐在教室里刷题，但我休学在家了。身体一直不太好，精神上也出了些问题，有易性症，也有抑郁症。最难受的时候总想一了百了，也做过伤害自己的事。说这些不是想卖惨，只是觉得应该老老实实告诉你，屏幕对面做这个软件的人，是个状态不太好的普通高中生。",
                keywords = listOf("16 岁", "休学在家", "易性症", "抑郁症"),
            )
            HighlightedText(
                text = "糯糯是我在家休学这段时间一点点做出来的。很多时候我一边难受一边写代码，写累了就躺一会儿，缓过来再继续。它不完美，bug 可能也不少，但我真的希望它能帮你省点事。如果你用着觉得还行，我就挺开心的。",
                keywords = listOf("糯糯是我在家休学这段时间一点点做出来的"),
            )
            Text("关于赞助", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "我做糯糯不是为了赚钱。它现在免费，以后也会一直免费开源，不会搞会员，也不会搞付费功能。你完全不用因为觉得不好意思就打赏，不打赏一样能用全部功能，我不会因为这个少给你更新或者卡你功能。如果它真的帮到你了，你手头也宽裕，想请我喝杯奶茶，我会很感激，但这纯属自愿，一分钱都不嫌少，不给我也完全没关系。",
                keywords = listOf("一直免费开源", "完全不用", "纯属自愿", "不给我也完全没关系"),
            )
            Text("想对你说的话", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "谢谢你愿意用我写的东西。你可能是拿它存资料、下视频、备份自己的东西，不管拿来做什么，希望你用得顺手。如果遇到问题，别憋着，来群里或者加我 QQ 告诉我，我有精力的时候都会看。也请你别拿它去干坏事，别传播侵权的东西，这是底线。",
                keywords = listOf("谢谢你愿意用我写的东西", "别拿它去干坏事"),
            )
            HighlightedText(
                text = "最后，如果你也正在很难受的时候，别一个人扛着。可以打 12356 心理援助热线，或者找身边信得过的人、专业的人说说。世界可能不怎么样，但总还有人在意你。谢谢你看到这里。",
                keywords = listOf("别一个人扛着", "12356 心理援助热线", "总还有人在意你"),
            )
            Spacer(Modifier.height(2.dp))
            Text("联系方式", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "我的 QQ：${AuthorContacts.QQ}（反馈问题可以加我，备注一下来意）",
                keywords = listOf(AuthorContacts.QQ),
            )
            TextButton(
                text = "复制 QQ 号",
                onClick = { clipboard.setText(AnnotatedString(AuthorContacts.QQ)) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            HighlightedText(
                text = "使用反馈交流群 1：QQ 群 ${AuthorContacts.GROUP1}\n使用反馈交流群 2：QQ 群 ${AuthorContacts.GROUP2}",
                keywords = listOf(AuthorContacts.GROUP1, AuthorContacts.GROUP2),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "加入群聊 1",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP1_URL) } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "加入群聊 2",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP2_URL) } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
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
        summary = "NuoNuo · ${BuildConfig.VERSION_NAME}",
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
                text = "版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            HighlightedText(
                text = "一只呆萌的链接解析下载器。把分享链接丢进来，剩下的交给糯糯。",
                keywords = listOf("呆萌", "把分享链接丢进来"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            HighlightedText(
                text = "糯糯是一个 16 岁休学在家的高中生做的免费开源软件。如果你愿意，可以在「设置 → 作者的话」里看看我想对你说的话。",
                keywords = listOf("免费开源", "作者的话"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("开源致谢", style = MiuixTheme.textStyles.subtitle)
                HighlightedText(
                    text = "· YunX（云析）— CYQawa\n  解析与下载引擎（AGPL-3.0）\n· link-downloader — MoyerZhang-Claude\n  yt-dlp 集成思路与平台清单参考（GPL-3.0）\n· yt-dlp\n  上千站点的通用视频解析引擎（Unlicense）\n· Chaquopy\n  在 Android 上运行 Python 3.13（MIT）\n· Miuix — compose-miuix-ui contributors\n  HyperOS 风格 Compose 组件库（Apache-2.0）\n· Sarasa Gothic / Sarasa Mono SC — 更纱黑体\n  界面字体（SIL OFL 1.1）",
                    keywords = listOf("yt-dlp", "Chaquopy", "YunX", "link-downloader"),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("许可协议", style = MiuixTheme.textStyles.subtitle)
                HighlightedText(
                    text = "糯糯是开源软件，以 GNU Affero 通用公共许可证 v3.0（AGPL-3.0）发布。你可以自由使用、修改和分发，但必须保留同样的开源许可并公开修改后的源代码。",
                    keywords = listOf("开源软件", "AGPL-3.0", "公开修改后的源代码"),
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
    val uriHandler = LocalUriHandler.current
    OverlayDialog(
        show = show,
        title = "QQ 交流群",
        summary = "扫码或点按钮加入，一起交流用法",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 470.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.qq_group_qr),
                contentDescription = "QQ 交流群二维码",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
            HighlightedText(
                text = "用手机 QQ 扫一扫，或者点下面的按钮直接申请加群。群内仅供交流使用，请勿发布违规内容。",
                keywords = listOf("扫一扫", "直接申请加群"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            HighlightedText(
                text = "使用反馈交流群 1：QQ 群 ${AuthorContacts.GROUP1}\n使用反馈交流群 2：QQ 群 ${AuthorContacts.GROUP2}",
                keywords = listOf(AuthorContacts.GROUP1, AuthorContacts.GROUP2),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "加入群聊 1",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP1_URL) } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "加入群聊 2",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP2_URL) } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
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
        summary = "完全自愿，不打赏也不影响任何功能",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.donation_qr),
                contentDescription = "赞赏码",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
            HighlightedText(
                text = "嗨，我是糯糯的作者 Moirania。做这个软件的时候我还在休学，状态时好时坏，但糯糯会一直免费开源，不会搞会员，也不会把任何功能锁起来收费。",
                keywords = listOf("一直免费开源", "不会搞会员"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            HighlightedText(
                text = "如果你用它用得顺手，手头也刚好宽裕，愿意请我喝杯奶茶，我会特别开心。不过这件事完全自愿，不打赏也能用全部功能，我不会因为这个少给你更新。你愿意用，我就已经很感激啦。",
                keywords = listOf("完全自愿", "不打赏也能用全部功能", "你愿意用，我就已经很感激啦"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "微信扫一扫上面的赞赏码即可",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
            HighlightedText(
                text = "Copyright (C) 2026 Moirania\nSPDX-License-Identifier: AGPL-3.0-or-later\n\n本程序是自由软件：你可以依据自由软件基金会发布的 GNU Affero 通用公共许可证第 3 版（或你选择的任何更新版本）条款重新分发和/或修改它。本程序按「现状」提供，不附带任何明示或暗示的担保。",
                keywords = listOf("AGPL-3.0-or-later", "自由软件"),
            )
            Text("YunX（云析）", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "Copyright (C) 2026 CYQawa\nGNU Affero General Public License v3.0\nhttps://github.com/CYQawa/YunX\n\n解析与下载引擎（网盘、视频解析、分片下载、Gopeed 内核桥接等）来自 YunX，糯糯在其基础上更换了界面与部分功能。",
                keywords = listOf("YunX", "AGPL"),
            )
            Text("link-downloader（链接解析下载器）", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "Copyright (C) MoyerZhang-Claude 及贡献者\nGNU General Public License v3.0\nhttps://github.com/MoyerZhang-Claude/link-downloader\n\n产品形态、平台支持清单、使用文档与 yt-dlp 集成方式参考了该项目。",
                keywords = listOf("link-downloader"),
            )
            Text("yt-dlp 与 Chaquopy", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "yt-dlp：Unlicense（公共领域），https://github.com/yt-dlp/yt-dlp\nyt-dlp-ejs：Unlicense AND MIT AND ISC\nChaquopy：Copyright (c) 2017-2025 Chaquo Ltd and contributors，MIT License\nPython：PSF License\n\nyt-dlp 用于解析 YouTube、X、TikTok、Instagram 等上千个网站；Chaquopy 让 Python 3.13 运行在 Android 应用内。",
                keywords = listOf("yt-dlp", "Chaquopy", "上千个网站"),
            )
            Text("Miuix", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "Copyright 2025, compose-miuix-ui contributors\nApache License 2.0\nhttps://github.com/compose-miuix-ui/miuix\n\nHyperOS 风格 Compose 组件库，糯糯的设置页与界面组件基于它构建。",
                keywords = listOf("Miuix"),
            )
            Text("Sarasa Gothic（更纱黑体）", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "Copyright (C) 2015-2026 Renzhi Li (aka. Belleve Invis)\nSIL Open Font License 1.1\nhttps://github.com/be5invis/Sarasa-Gothic\n\n界面默认使用 Sarasa Mono SC Regular 字体；用户也可以在设置里导入自己的字体文件替换它。",
                keywords = listOf("Sarasa Mono SC", "导入自己的字体文件"),
            )
            Text("其他第三方库", style = MiuixTheme.textStyles.subtitle)
            HighlightedText(
                text = "AndroidX / Jetpack Compose（Apache-2.0）、OkHttp（Apache-2.0）、Room（Apache-2.0）、kotlinx.coroutines（Apache-2.0）、kotlinx.serialization（Apache-2.0）等。完整许可文本见源代码仓库中的 LICENSES 目录。",
                keywords = listOf("Apache-2.0", "LICENSES"),
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}
