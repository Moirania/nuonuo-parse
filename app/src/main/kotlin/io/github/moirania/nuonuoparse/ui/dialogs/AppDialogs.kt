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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.moirania.nuonuoparse.BuildConfig
import io.github.moirania.nuonuoparse.R
import io.github.moirania.nuonuoparse.ui.components.ZoomableImageDialog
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
    const val GITHUB_REPO = "https://github.com/Moirania/nuonuo-parse"
    const val GITHUB_RELEASE = "https://github.com/Moirania/nuonuo-parse/releases"
}

private val ParagraphStyle
    @Composable get() = MiuixTheme.textStyles.body2

/** 高亮语气：让声明、警告、路径、账号、鼓励使用不同颜色区分。 */
enum class HighlightTone { PRIMARY, CORAL, AMBER, TEAL, BLUE, VIOLET }

data class HighlightRule(val phrase: String, val tone: HighlightTone)

fun H(phrase: String, tone: HighlightTone = HighlightTone.PRIMARY) = HighlightRule(phrase, tone)

private data class ToneColors(val text: Color, val bg: Color)

@Composable
private fun toneColors(tone: HighlightTone): ToneColors {
    val m = MiuixTheme.colorScheme
    val dark = (m.background.red + m.background.green + m.background.blue) < 1.5f
    return when (tone) {
        HighlightTone.PRIMARY -> {
            val c = if (dark) Color(0xFFFFC94D) else Color(0xFFB87A00)
            ToneColors(c, m.primary.copy(alpha = 0.16f))
        }
        HighlightTone.CORAL -> {
            val c = if (dark) Color(0xFFFF7D88) else Color(0xFFD92D3B)
            ToneColors(c, c.copy(alpha = 0.13f))
        }
        HighlightTone.AMBER -> {
            val c = if (dark) Color(0xFFFFB65C) else Color(0xFFC26200)
            ToneColors(c, c.copy(alpha = 0.14f))
        }
        HighlightTone.TEAL -> {
            val c = if (dark) Color(0xFF4BD8B5) else Color(0xFF0B8A6C)
            ToneColors(c, c.copy(alpha = 0.13f))
        }
        HighlightTone.BLUE -> {
            val c = if (dark) Color(0xFF7BB4FF) else Color(0xFF1E6FE0)
            ToneColors(c, c.copy(alpha = 0.13f))
        }
        HighlightTone.VIOLET -> {
            val c = if (dark) Color(0xFFC8A4FF) else Color(0xFF8644CC)
            ToneColors(c, c.copy(alpha = 0.13f))
        }
    }
}

/**
 * 多色重点高亮文本：keywords 用主题色（PRIMARY），rules 可分别指定颜色。
 * 同一处文字只应用一个颜色，较长词组优先，避免嵌套覆盖导致颜色混乱。
 */
@Composable
fun HighlightedText(
    text: String,
    keywords: List<String> = emptyList(),
    rules: List<HighlightRule> = emptyList(),
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = ParagraphStyle,
    color: Color = MiuixTheme.colorScheme.onSurfaceSecondary,
    textAlign: TextAlign? = null,
) {
    val toneStyles = HighlightTone.entries.associateWith { toneColors(it) }
    val allRules = rules + keywords
        .filter { k -> rules.none { r -> r.phrase == k } }
        .map { HighlightRule(it, HighlightTone.PRIMARY) }

    val annotated = buildAnnotatedString {
        append(text)
        data class SpanCand(val start: Int, val end: Int, val tone: HighlightTone)
        val candidates = mutableListOf<SpanCand>()
        allRules.filter { it.phrase.isNotBlank() }.forEach { rule ->
            var idx = text.indexOf(rule.phrase)
            while (idx >= 0) {
                candidates.add(SpanCand(idx, idx + rule.phrase.length, rule.tone))
                idx = text.indexOf(rule.phrase, idx + 1)
            }
        }
        val sorted = candidates.sortedWith(
            compareByDescending<SpanCand> { it.end - it.start }.thenBy { it.start },
        )
        val chosen = mutableListOf<SpanCand>()
        for (c in sorted) {
            if (chosen.none { it.start < c.end && c.start < it.end }) chosen.add(c)
        }
        chosen.sortedBy { it.start }.forEach { c ->
            val tc = toneStyles[c.tone] ?: toneStyles.getValue(HighlightTone.PRIMARY)
            addStyle(
                SpanStyle(color = tc.text, background = tc.bg, fontWeight = FontWeight.Bold),
                c.start,
                c.end,
            )
        }
    }
    Text(text = annotated, modifier = modifier, style = style, color = color, textAlign = textAlign)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.subtitle,
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 2.dp),
    )
}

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

/** 可点击放大的二维码 / 图片区块。 */
@Composable
private fun ClickableQrImage(
    imageRes: Int,
    contentDesc: String,
    dialogTitle: String,
    maxHeight: Int = 200,
    caption: String? = null,
) {
    var showViewer by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = contentDesc,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showViewer = true },
            contentScale = ContentScale.Fit,
        )
        if (caption != null) {
            HighlightedText(
                text = caption,
                rules = listOf(
                    H("点击二维码图片可以放大", HighlightTone.BLUE),
                    H("点击上面的赞赏码就能放大", HighlightTone.BLUE),
                    H("点图片可放大查看", HighlightTone.BLUE),
                ),
                style = MiuixTheme.textStyles.footnote2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(
            text = "放大查看图片（可缩放、保存到相册）",
            onClick = { showViewer = true },
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
    ZoomableImageDialog(
        show = showViewer,
        imageRes = imageRes,
        title = dialogTitle,
        onDismiss = { showViewer = false },
    )
}

/** 开源免费 · 禁止倒卖提示。 */
@Composable
fun AntiResaleDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    OverlayDialog(
        show = show,
        title = "开源免费 · 禁止倒卖",
        summary = "花钱买来的，说明你被骗了",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HighlightedText(
                text = "糯糯是开源免费的软件，以 AGPL-3.0 协议公开全部源代码，全部功能永久免费。你可以自由下载、安装、使用和分享安装包，也可以自己修改编译，但任何人都没有权利拿它收费赚钱。",
                rules = listOf(
                    H("开源免费", HighlightTone.TEAL),
                    H("全部功能永久免费", HighlightTone.TEAL),
                    H("AGPL-3.0", HighlightTone.BLUE),
                    H("没有权利拿它收费赚钱", HighlightTone.CORAL),
                ),
            )
            SectionTitle("哪些行为属于倒卖？")
            HighlightedText(
                text = "以下这些都属于违规倒卖或变相收费：在网店或闲鱼等平台售卖安装包；建「付费群」「会员群」把安装包当群文件卖；收「代解析」「代下载」服务费却拿不出任何自有技术服务；把软件改个名字、换个图标，包装成「破解版」「内部版」「会员解锁版」拿去卖钱。",
                rules = listOf(
                    H("属于违规倒卖或变相收费", HighlightTone.CORAL),
                    H("售卖安装包", HighlightTone.CORAL),
                    H("付费群", HighlightTone.AMBER),
                    H("代解析", HighlightTone.AMBER),
                    H("代下载", HighlightTone.AMBER),
                    H("破解版", HighlightTone.CORAL),
                    H("会员解锁版", HighlightTone.CORAL),
                ),
            )
            SectionTitle("如果你已经花钱买了，请这样做")
            HighlightedText(
                text = "第一步：别忍气吞声，立刻在付款平台或网店申请退款，理由写「开源免费软件被倒卖」。第二步：保留订单和聊天记录截图，向平台举报该商家。第三步：以后只从下面的官方地址下载，不要再去搜来路不明的安装包。",
                rules = listOf(
                    H("立刻在付款平台或网店申请退款", HighlightTone.CORAL),
                    H("开源免费软件被倒卖", HighlightTone.AMBER),
                    H("保留订单和聊天记录截图", HighlightTone.BLUE),
                    H("向平台举报该商家", HighlightTone.CORAL),
                    H("官方地址下载", HighlightTone.TEAL),
                ),
            )
            TextButton(
                text = "打开官方 GitHub Releases（唯一官方下载渠道）",
                onClick = { runCatching { uriHandler.openUri(AuthorContacts.GITHUB_RELEASE) } },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            SectionTitle("作者自愿打赏声明")
            HighlightedText(
                text = "软件不内购、无会员、无开屏广告，也没有任何功能锁定。下面的赞赏码只是留给愿意主动支持我的人：完全自愿，不赞赏照样能用一辈子，绝对不会因为不付钱就少更新或者卡功能。",
                rules = listOf(
                    H("不内购、无会员、无开屏广告", HighlightTone.TEAL),
                    H("完全自愿", HighlightTone.VIOLET),
                    H("不赞赏照样能用一辈子", HighlightTone.VIOLET),
                ),
            )
            ClickableQrImage(
                imageRes = R.drawable.donation_qr,
                contentDesc = "赞赏码",
                dialogTitle = "赞赏码 · 完全自愿",
                maxHeight = 165,
                caption = "微信扫码即可。点击二维码图片可以放大，不用眯着眼看。",
            )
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
        summary = "从复制链接到打开文件，一篇讲清楚",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle("1. 怎么把链接放进糯糯？")
            HighlightedText(
                text = "方法一（最省事）：在网盘 App 或浏览器里点「分享 → 复制链接」，切回糯糯，首页顶部会出现「剪贴板里发现链接」，点「粘贴」再点「解析一下」。\n方法二：整段分享文案（带提取码、解压码、口令）直接粘进输入框，糯糯会自动把网址和提取码挑出来。\n方法三：在别的 App 里点「分享」，选「糯糯」，会自动填入并立刻开始解析。",
                rules = listOf(
                    H("剪贴板里发现链接", HighlightTone.BLUE),
                    H("自动把网址和提取码挑出来", HighlightTone.PRIMARY),
                    H("自动填入并立刻开始解析", HighlightTone.TEAL),
                ),
            )
            SectionTitle("2. 支持哪些链接？不同链接走哪个引擎？")
            HighlightedText(
                text = "网盘与代码托管：夸克、UC、迅雷、百度、139 云盘、123 云盘、115 网盘、光鸭云盘、蓝奏云优享版、蓝奏云，以及 GitHub 仓库 / Release / 文件。这些优先走 YunX 解析引擎。\n\n视频与图文：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号。这些也走 YunX 引擎。\n\n通用网站（yt-dlp 引擎）：YouTube、X（推特）、TikTok、Instagram 以及 yt-dlp 支持的上千个网站。不是上面认识的链接，糯糯会自动交给 yt-dlp；如果 YunX 解析失败，报错页也有「用通用引擎再试一次」按钮。\n\n目前不支持：Telegram 私密文件、磁力链接与 BT 种子，看到这类链接请换别的工具。",
                rules = listOf(
                    H("YunX 解析引擎", HighlightTone.PRIMARY),
                    H("yt-dlp", HighlightTone.BLUE),
                    H("上千个网站", HighlightTone.BLUE),
                    H("用通用引擎再试一次", HighlightTone.TEAL),
                    H("目前不支持", HighlightTone.CORAL),
                    H("Telegram 私密文件、磁力链接与 BT 种子", HighlightTone.CORAL),
                ),
            )
            SectionTitle("3. 为什么要登录账号？怎么登录？")
            HighlightedText(
                text = "很多网盘不登录就不给直链，或者只给很慢的游客通道。B站等平台不登录只能拿到标清画质。\n\n在「设置 → 网盘账号 / 视频平台账号」里点对应平台，就会打开官方网页登录页（或扫码、短信、账号密码、手动填 Cookie，和 YunX 的登录方式一致）。登录凭证只保存在你手机本地的数据库里，不会上传到任何服务器。\n\n如果解析时提示「未登录」或「请先登录」，报错卡片和详情页上的提示是可以直接点的，点一下就能跳到对应平台的登录页。登录好后回来点「重试」即可。\n\n已登录的平台点进去可以管理多个账号：设主账号、改备注、退出单个账号或添加新账号。",
                rules = listOf(
                    H("官方网页登录页", HighlightTone.PRIMARY),
                    H("只保存在你手机本地的数据库里，不会上传到任何服务器", HighlightTone.TEAL),
                    H("提示是可以直接点的", HighlightTone.BLUE),
                    H("点一下就能跳到对应平台的登录页", HighlightTone.BLUE),
                    H("设主账号、改备注、退出", HighlightTone.AMBER),
                ),
            )
            SectionTitle("4. YouTube / X 等国外网站要注意什么？")
            HighlightedText(
                text = "国内直连一般打不开 YouTube、X、TikTok，需要先在自己手机上开启可用的代理 / VPN 网络（按规则分流即可，糯糯会走系统网络）。部分网站的高清格式或会员内容还要求提供登录 Cookie，否则可能返回「需要登录」或「格式不可用」。另外内置 yt-dlp 运行时只打包了 arm64-v8a，极老旧的 32 位手机装不上。",
                rules = listOf(
                    H("需要先在自己手机上开启可用的代理 / VPN 网络", HighlightTone.CORAL),
                    H("登录 Cookie", HighlightTone.BLUE),
                    H("arm64-v8a", HighlightTone.AMBER),
                ),
            )
            SectionTitle("5. 文件下载到哪了？怎么直接打开？")
            HighlightedText(
                text = "所有下载完成的文件统一放在系统「下载」目录下的糯糯文件夹里，完整路径是 /storage/emulated/0/Download/糯糯/ ，不会东一个西一个散落在相册、视频或应用私有目录里。\n\n不用再去翻文件夹：在「下载」页找到已完成的任务，点一下卡片或「打开文件」按钮就能直接调起播放器、看图软件或安装器；图片还能直接在软件内查看。也可以点「所在目录」跳到系统文件夹位置。",
                rules = listOf(
                    H("/storage/emulated/0/Download/糯糯/", HighlightTone.BLUE),
                    H("点一下卡片或「打开文件」按钮就能直接调起", HighlightTone.TEAL),
                    H("图片还能直接在软件内查看", HighlightTone.TEAL),
                    H("「所在目录」", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("6. 常见问题与合规提醒")
            HighlightedText(
                text = "解析失败：先检查链接有没有被截断、提取码对不对；网盘类检查账号是否登录；国外网站检查网络；再试试通用引擎。\n下载没速度：不同网盘对非会员限速明显，登录大号会员账号通常会好很多；也可以在设置里调大下载线程数。\n版权与合规：糯糯仅供个人学习与备份使用，请不要下载、转存或传播盗版、涉密或侵犯他人权益的内容，下载内容的版权归原权利人所有。",
                rules = listOf(
                    H("先检查链接有没有被截断、提取码对不对", HighlightTone.PRIMARY),
                    H("检查账号是否登录", HighlightTone.BLUE),
                    H("仅供个人学习与备份使用", HighlightTone.AMBER),
                    H("请不要下载、转存或传播盗版、涉密或侵犯他人权益的内容", HighlightTone.CORAL),
                ),
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** 想对用户说的话（原「作者的话」），刘雨欣女生口吻。 */
@Composable
fun AuthorWordsDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    OverlayDialog(
        show = show,
        title = "想对用户说的话",
        summary = "我是刘雨欣，这些是我自己的真心话",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle("一、先介绍一下我自己")
            HighlightedText(
                text = "我叫刘雨欣，你们也可以直接叫我雨欣。今年 16 岁，本来该上高二，现在休学在家。\n\n写这个软件的不是什么工作室，也不是什么团队，就是我一个人。屏幕对面跟你说话的，就是一个普通的女孩子，只不过我的身体跟我的心思，打娘胎里就有点合不来。",
                rules = listOf(
                    H("刘雨欣", HighlightTone.VIOLET),
                    H("雨欣", HighlightTone.VIOLET),
                    H("16 岁", HighlightTone.PRIMARY),
                    H("高二", HighlightTone.PRIMARY),
                    H("休学在家", HighlightTone.AMBER),
                    H("就是一个人", HighlightTone.VIOLET),
                    H("普通的女孩子", HighlightTone.VIOLET),
                ),
            )
            SectionTitle("二、什么是易性症？说人话就是……")
            HighlightedText(
                text = "我病历上写的病之一叫「易性症」（现在医学上更常叫性别不一致或性别焦虑）。说人话就是：我出生时被当成男孩，户口本、学籍信息上写的也都是男生，可我从很小很小的时候起，心里就特别笃定地觉得自己应该是女孩子。\n\n这个感觉不是网上跟风学来的，也不是长大了叛逆、故意唱反调。小时候我也说不上来为什么，就是穿裙子会开心，被叫哥哥会心里一沉，被当男孩使唤会觉得难受。到了青春期，身体开始往男生的方向长，声音变粗、骨骼变宽，那几年我照镜子特别煎熬，明明那是我自己的脸、自己的身体，看着却像在看一个陌生人，像是硬被塞进了一件根本不合身、又脱不下来的衣服里。\n\n所以现在我尽量用女孩子的样子和名字生活，听到别人叫我「雨欣」、叫我「妹妹」，我会觉得心里松快一点，觉得「对，这才是我」。反过来，被不熟的人拿性别开玩笑、被喊作「伪娘」或者更难听的话，表面上我可能不说话，回去之后能难受一整天。",
                rules = listOf(
                    H("易性症", HighlightTone.VIOLET),
                    H("性别不一致或性别焦虑", HighlightTone.BLUE),
                    H("心里就特别笃定地觉得自己应该是女孩子", HighlightTone.VIOLET),
                    H("不是网上跟风学来的", HighlightTone.PRIMARY),
                    H("看着却像在看一个陌生人", HighlightTone.CORAL),
                    H("这才是我", HighlightTone.TEAL),
                    H("回去之后能难受一整天", HighlightTone.AMBER),
                ),
            )
            SectionTitle("三、什么是抑郁症？真不是「想开点」就好")
            HighlightedText(
                text = "我同时还在吃抑郁症的药。很多人一听抑郁症，觉得就是心情不好、矫情、抗压能力差。真不是这么回事。心情不好是有件事惹你不高兴了，睡一觉或者吃顿好的能缓过来；抑郁症是没来由地往下沉，像脑子里一直罩着一层灰蒙蒙的玻璃。\n\n得这个病的时候，做什么都没意思。以前喜欢看的视频刷两下就烦了，手机拿在手里也不知道要点开谁，肚子明明饿却觉得吃饭是件特别麻烦的事，有时候躺着躺着一天就过去了，连起来洗个脸都要跟自己斗争半天。最难受的时候脑子像锈住了一样，别人跟我说话我要反应好几秒。\n\n我也有过不想活、想一了百了的时候，也做过伤害自己的事。现在说这些语气很平，但当时不是装出来的，是真的觉得疼得没处躲。所以医生给我开的药我一直按时吃着，定期去复诊。精神疾病跟高血压、糖尿病一样，是身体生病了，吃药是在治病，不丢人，更不是「想不开」。休学也是医生和家里人商量后的决定，先把命和状态稳住，书以后再说。",
                rules = listOf(
                    H("真不是「想开点」就好", HighlightTone.CORAL),
                    H("不是这么回事", HighlightTone.AMBER),
                    H("做什么都没意思", HighlightTone.CORAL),
                    H("我也有过不想活、想一了百了的时候", HighlightTone.CORAL),
                    H("按时吃着", HighlightTone.TEAL),
                    H("是身体生病了，吃药是在治病，不丢人", HighlightTone.TEAL),
                    H("先把命和状态稳住", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("四、那糯糯是怎么来的？")
            HighlightedText(
                text = "休学在家的日子其实挺空的，白天黑夜经常颠倒，一觉醒来窗外天都黑了，手机里也没人说话，时间长了人会觉得自己特别没用。\n\n糯糯就是在这段时间里一点点写出来的。起因也很小，就是自己下网盘文件、下视频的时候被广告和限速烦得不行，干脆自己动手做一个顺手的。状态好的那几天我就多写一会儿，写完一个页面能盯着看好久；状态不好、手抖或者脑子发懵的时候，我就把电脑合上躺一会儿，等缓过来再打开接着改。有些 bug 卡了我好几天，改好那一刻我能开心得想跟谁说，可翻遍列表也不知道发给谁。\n\n所以你们要是觉得这个软件好用，跟我说一声，我是真的会高兴很久。不是客套，是真的有人用我辛辛苦苦写的东西，让我觉得我待在家里也不是白待着。",
                rules = listOf(
                    H("一点点写出来的", HighlightTone.VIOLET),
                    H("被广告和限速烦得不行", HighlightTone.AMBER),
                    H("等缓过来再打开接着改", HighlightTone.PRIMARY),
                    H("我待在家里也不是白待着", HighlightTone.TEAL),
                ),
            )
            SectionTitle("五、关于赞助（请一定看清楚这段）")
            HighlightedText(
                text = "先说死：糯糯现在免费，以后也一直免费开源，不会有会员，不会有内购解锁，也不会插广告。\n\n我是女生，跟你们说话也不用绕弯子：赞赏码放在那里，纯粹是你自己乐不乐意。你用它省了心、省了钱，手头也宽裕，愿意扫一下请我喝杯奶茶或者买杯果茶，我会特别开心，这是你的心意；你要是没这个打算，或者自己零花钱也紧巴巴的，一分钱都不用给，直接用就行，别有任何心理负担。我不缺你这一杯奶茶，更不会因为谁没赞赏就把功能锁上。你们愿意免费地用、愿意把它分享给真正需要的人，对我来说就已经很好啦。",
                rules = listOf(
                    H("一直免费开源", HighlightTone.TEAL),
                    H("不会有会员，不会有内购解锁，也不会插广告", HighlightTone.TEAL),
                    H("你自己乐不乐意", HighlightTone.VIOLET),
                    H("一分钱都不用给，直接用就行", HighlightTone.TEAL),
                    H("别有任何心理负担", HighlightTone.VIOLET),
                    H("更不会因为谁没赞赏就把功能锁上", HighlightTone.CORAL),
                ),
            )
            ClickableQrImage(
                imageRes = R.drawable.donation_qr,
                contentDesc = "赞赏码",
                dialogTitle = "请我喝杯奶茶 · 完全自愿",
                maxHeight = 160,
                caption = "点图片可放大查看。心意领了，不赞赏也一样是好朋友。",
            )
            SectionTitle("六、最后想跟你们说的几句体己话")
            HighlightedText(
                text = "用软件归用软件，大家也要有分边界的时候：请别拿糯糯去倒卖赚钱、去传播盗版或者干违法的事，出了问题最后背锅的还是分享资源的人。\n\n如果你碰巧也是一个正在休学、或者正在吃精神类药、或者对自己的性别也很迷茫的人，我想跟你说：你不奇怪，也不需要觉得自己是异类。难受的时候别硬撑着装没事，有条件的话去医院精神科看看，药该吃就吃。全国心理援助热线是 12356，情绪崩到快撑不住的时候打过去，会有人接。身边人要是能信得过，也可以试着跟他们说两句——有时候说出来不一定马上解决，但至少不用一个人憋在心里发慌。\n\n谢谢你愿意看完这么多话，也谢谢你来用我写的糯糯。",
                rules = listOf(
                    H("请别拿糯糯去倒卖赚钱", HighlightTone.CORAL),
                    H("你不奇怪，也不需要觉得自己是异类", HighlightTone.VIOLET),
                    H("药该吃就吃", HighlightTone.TEAL),
                    H("12356", HighlightTone.BLUE),
                    H("谢谢你愿意看完这么多话", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("想找我聊天或反馈问题？")
            HighlightedText(
                text = "我的 QQ：${AuthorContacts.QQ}\n使用反馈群 1：${AuthorContacts.GROUP1}\n使用反馈群 2：${AuthorContacts.GROUP2}\n加我 QQ 或者申请加群都可以，群里大家也可以一起交流用法、报 bug。发问题时带上链接类型和报错截图，我能更快看明白。",
                rules = listOf(
                    H(AuthorContacts.QQ, HighlightTone.BLUE),
                    H(AuthorContacts.GROUP1, HighlightTone.BLUE),
                    H(AuthorContacts.GROUP2, HighlightTone.BLUE),
                    H("带上链接类型和报错截图", HighlightTone.PRIMARY),
                ),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "复制 QQ 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.QQ)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "复制群号 1",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP1)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        summary = "NuoNuo · 版本 ${BuildConfig.VERSION_NAME}",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon),
                contentDescription = "糯糯",
                modifier = Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
            Text(text = "NuoNuo（糯糯）", style = MiuixTheme.textStyles.title3, color = MiuixTheme.colorScheme.onSurface)
            Text(
                text = "版本 ${BuildConfig.VERSION_NAME}（versionCode ${BuildConfig.VERSION_CODE}）",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            HighlightedText(
                text = "一只呆萌的链接解析下载器。作者刘雨欣，16 岁休学在家的女生，一个人在休学期间慢慢写出来的免费开源软件。",
                rules = listOf(
                    H("呆萌的链接解析下载器", HighlightTone.PRIMARY),
                    H("刘雨欣", HighlightTone.VIOLET),
                    H("免费开源软件", HighlightTone.TEAL),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                SectionTitle("软件声明与隐私")
                HighlightedText(
                    text = "· 开源免费、禁止倒卖：全部功能永久免费，源码在 GitHub 公开。凡是以「糯糯会员」「付费版」名义收钱的都是骗子。\n· 账号隐私：网盘和视频平台的 Cookie / Token 只保存在本机私有数据库中，解析与下载直接由你的手机发往对应平台，不经过作者服务器。\n· 下载位置：所有文件保存在 /storage/emulated/0/Download/糯糯/ 目录。\n· 免责声明：本软件仅作为链接解析与下载技术工具，用户通过它获取的内容版权归原作者所有。请勿用于侵犯他人合法权益或违反法律法规的用途，因使用不当产生的后果由使用者自行承担。",
                    rules = listOf(
                        H("禁止倒卖", HighlightTone.CORAL),
                        H("都是骗子", HighlightTone.CORAL),
                        H("只保存在本机私有数据库中", HighlightTone.TEAL),
                        H("不经过作者服务器", HighlightTone.TEAL),
                        H("/storage/emulated/0/Download/糯糯/", HighlightTone.BLUE),
                        H("版权归原作者所有", HighlightTone.AMBER),
                        H("后果由使用者自行承担", HighlightTone.CORAL),
                    ),
                )
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                Text("开源致谢", style = MiuixTheme.textStyles.subtitle)
                HighlightedText(
                    text = "· YunX（云析）— CYQawa：解析引擎、下载引擎、原版网盘/视频登录逻辑与界面源码（AGPL-3.0）。本软件的登录页与账号管理直接移植自 YunX 源码。\n· link-downloader — MoyerZhang-Claude：yt-dlp 通用引擎集成思路与平台参考（GPL-3.0）。\n· yt-dlp / yt-dlp-ejs：通用网站视频解析核心（Unlicense / MIT / ISC）。\n· Chaquopy 与 Python：在 Android 内运行 Python 3.13（MIT / PSF）。\n· Miuix — compose-miuix-ui contributors：HyperOS 风格界面组件库（Apache-2.0）。\n· Gopeed：引擎内集成的下载内核桥接。\n· Sarasa Gothic（更纱黑体）— Belleve Invis：界面默认等宽字体（SIL OFL 1.1，安装包内置常用汉字子集以减小体积）。",
                    rules = listOf(
                        H("YunX（云析）", HighlightTone.PRIMARY),
                        H("直接移植自 YunX 源码", HighlightTone.TEAL),
                        H("link-downloader", HighlightTone.BLUE),
                        H("yt-dlp", HighlightTone.BLUE),
                        H("Chaquopy", HighlightTone.VIOLET),
                        H("Miuix", HighlightTone.AMBER),
                        H("Sarasa", HighlightTone.TEAL),
                    ),
                )
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                SectionTitle("开源许可证")
                HighlightedText(
                    text = "糯糯采用 GNU AGPL v3.0 或更高版本开源。你可以修改它并分发修改版，但必须同样以 AGPL 协议公开源码并保留版权声明。",
                    rules = listOf(H("GNU AGPL v3.0", HighlightTone.BLUE), H("公开源码并保留版权声明", HighlightTone.PRIMARY)),
                )
            }
            Text(
                text = "项目主页与更新下载：github.com/Moirania/nuonuo-parse（点击打开）",
                style = ParagraphStyle,
                color = MiuixTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .clickable { runCatching { uriHandler.openUri(AuthorContacts.GITHUB_REPO) } },
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}

/** QQ 交流群二维码（点击可放大）。 */
@Composable
fun QqGroupDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    OverlayDialog(
        show = show,
        title = "QQ 交流群",
        summary = "群二维码点一下就能放大",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ClickableQrImage(
                imageRes = R.drawable.qq_group_qr,
                contentDesc = "QQ 交流群二维码",
                dialogTitle = "QQ 交流群二维码",
                maxHeight = 250,
                caption = "手机 QQ 扫一扫加群；如果扫不出来，点击二维码图片可以放大或保存到相册。",
            )
            HighlightedText(
                text = "群 1 群号：${AuthorContacts.GROUP1}\n群 2 群号：${AuthorContacts.GROUP2}\n两个群都是使用反馈交流群，也可以加我 QQ ${AuthorContacts.QQ} 单聊。群二维码看不清或者过期时，直接搜群号或点下面的按钮申请加群最稳。",
                rules = listOf(
                    H(AuthorContacts.GROUP1, HighlightTone.BLUE),
                    H(AuthorContacts.GROUP2, HighlightTone.BLUE),
                    H(AuthorContacts.QQ, HighlightTone.VIOLET),
                    H("直接搜群号或点下面的按钮申请加群最稳", HighlightTone.TEAL),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "复制群 1 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP1)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "复制群 2 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP2)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

/** 请作者喝奶茶（赞赏码点击放大 + 保存到相册）。 */
@Composable
fun DonationDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = "请作者喝杯奶茶",
        summary = "完全自愿，不打赏也能用全部功能",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ClickableQrImage(
                imageRes = R.drawable.donation_qr,
                contentDesc = "赞赏码",
                dialogTitle = "赞赏码 · 刘雨欣",
                maxHeight = 235,
                caption = "二维码有点小？点击上面的赞赏码就能放大到全屏，还能保存到相册慢慢扫。",
            )
            HighlightedText(
                text = "嗨，我是刘雨欣。糯糯从做出来那天起就没打算收钱：一直免费开源，不搞会员，不插广告，也不会把哪个功能藏起来单独卖钱。",
                rules = listOf(
                    H("刘雨欣", HighlightTone.VIOLET),
                    H("一直免费开源", HighlightTone.TEAL),
                    H("不搞会员，不插广告", HighlightTone.TEAL),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            HighlightedText(
                text = "你用它用得顺手，手头又刚好宽裕，愿意请我喝杯奶茶，我会开心一整天。不过完全自愿、随缘就好，不打赏照样用全部功能，一分钱都不给我也不会少你更新。你愿意来用，我就已经很知足啦。",
                rules = listOf(
                    H("开心一整天", HighlightTone.VIOLET),
                    H("完全自愿、随缘就好", HighlightTone.VIOLET),
                    H("不打赏照样用全部功能", HighlightTone.TEAL),
                    H("已经很知足啦", HighlightTone.PRIMARY),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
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
            modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HighlightedText(
                text = "下面这些是糯糯用到的开源组件和各自适用的许可证。简单说：别人的开源成果我们注明出处、遵守条款；糯糯自己的代码也全部公开，但请遵守 AGPL 与「不得倒卖」的约定。",
                rules = listOf(H("注明出处、遵守条款", HighlightTone.TEAL), H("全部公开", HighlightTone.BLUE), H("AGPL", HighlightTone.PRIMARY)),
            )
            SectionTitle("糯糯（NuoNuo）")
            HighlightedText(
                text = "Copyright (C) 2026 Moirania（作者：刘雨欣）\n协议：AGPL-3.0-or-later\n\n本程序是自由软件：你可以依据自由软件基金会发布的 GNU Affero 通用公共许可证第 3 版（或更新版本）重新分发和修改它。本程序按「现状」提供，不附带任何明示或暗示的担保。",
                rules = listOf(H("AGPL-3.0-or-later", HighlightTone.BLUE), H("自由软件", HighlightTone.TEAL), H("不附带任何明示或暗示的担保", HighlightTone.AMBER)),
            )
            SectionTitle("YunX（云析）— 核心引擎与登录界面")
            HighlightedText(
                text = "Copyright (C) 2026 CYQawa · AGPL-3.0\nhttps://github.com/CYQawa/YunX\n\n解析、下载、网盘/视频账号仓库，以及各平台的登录页、账号 ViewModel 与多账号逻辑均直接来源于 YunX 源码。因 YunX 采用 AGPL-3.0，糯糯作为衍生作品同样以 AGPL-3.0 完整开源。",
                rules = listOf(H("YunX", HighlightTone.PRIMARY), H("AGPL-3.0", HighlightTone.BLUE), H("直接来源于 YunX 源码", HighlightTone.TEAL)),
            )
            SectionTitle("link-downloader")
            HighlightedText(
                text = "Copyright (C) MoyerZhang-Claude 及贡献者 · GPL-3.0\nhttps://github.com/MoyerZhang-Claude/link-downloader\n\n参考了其 yt-dlp 引擎版本选型、平台支持范围与登录产品设计。",
                rules = listOf(H("GPL-3.0", HighlightTone.BLUE), H("yt-dlp", HighlightTone.PRIMARY)),
            )
            SectionTitle("yt-dlp · Chaquopy · Python")
            HighlightedText(
                text = "yt-dlp：Unlicense（公共领域，可自由使用）\nyt-dlp-ejs：Unlicense AND MIT AND ISC\nChaquopy：MIT（Copyright (c) 2017-2025 Chaquo Ltd and contributors）\nPython 运行时：PSF License\n\nyt-dlp 负责上千个通用网站的视频解析；Chaquopy 让 Python 3.13 能在 Android 里跑起来。",
                rules = listOf(H("Unlicense", HighlightTone.TEAL), H("MIT", HighlightTone.BLUE), H("PSF License", HighlightTone.VIOLET), H("上千个通用网站的视频解析", HighlightTone.PRIMARY)),
            )
            SectionTitle("Miuix 与 Sarasa Gothic 字体")
            HighlightedText(
                text = "Miuix：Apache License 2.0，Copyright 2025 compose-miuix-ui contributors。HyperOS 风格的设置项、卡片、开关与弹窗组件都基于它构建。\n\nSarasa Mono SC（更纱黑体）：SIL Open Font License 1.1，Copyright (C) 2015-2026 Renzhi Li。字体允许嵌入软件免费分发，但字体文件本身不可单独售卖。为减小安装包体积，安装包内内置的是保留 GB2312 常用汉字与符号的字体子集，未修改字形设计；你也可以在设置里换成自己的字体文件。",
                rules = listOf(H("Apache License 2.0", HighlightTone.BLUE), H("SIL Open Font License 1.1", HighlightTone.TEAL), H("不可单独售卖", HighlightTone.CORAL), H("字体子集", HighlightTone.AMBER)),
            )
            SectionTitle("其他第三方库")
            HighlightedText(
                text = "AndroidX / Jetpack Compose、OkHttp、Room、kotlinx.coroutines、kotlinx.serialization 等均为 Apache-2.0 协议。完整许可证原文见项目仓库的 LICENSES 目录与 THIRD_PARTY_NOTICES.md。",
                rules = listOf(H("Apache-2.0", HighlightTone.BLUE), H("LICENSES", HighlightTone.PRIMARY)),
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}
