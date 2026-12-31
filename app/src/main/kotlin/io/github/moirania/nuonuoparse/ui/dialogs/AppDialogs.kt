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
                    H("永久免费", HighlightTone.PRIMARY),
                    H("AGPL", HighlightTone.PRIMARY),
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
                    H("开源免费", HighlightTone.AMBER),
                    H("官方", HighlightTone.PRIMARY),
                    H("官方地址", HighlightTone.AMBER),
                    H("申请退款", HighlightTone.BLUE),
                    H("保留订单", HighlightTone.VIOLET),
                    H("举报", HighlightTone.PRIMARY),
                ),
            )
            TextButton(
                text = "打开官方 GitHub Releases（唯一官方下载渠道）",
                onClick = { runCatching { uriHandler.openUri(AuthorContacts.GITHUB_RELEASE) } },
                modifier = Modifier.fillMaxWidth(),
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
            SectionTitle("倒卖者最常用的几句鬼话，别信")
            HighlightedText(
                text = "话术一：「这是官方授权的内部会员版 / 永久激活版」。真相：作者从来没有授权任何网店、个人或 QQ 群卖会员，软件压根没有会员系统，所谓授权书全是自己 P 图做的假图。\n话术二：「收 9.9 元只是整理资源和教程辛苦费，自动发货」。真相：把免费的安装包复制进网盘链接不叫辛苦劳动，利用信息差收你钱就是变相倒卖。\n话术三：「这是破解版 / 解锁版，比免费版功能多」。真相：糯糯所有功能本来就是全解锁的，不存在多出来的隐藏功能，改包的人反而可能在安装包里塞广告 SDK、恶意代码或盗号木马。\n话术四：「买断源码，教你搭建自己的收费平台」。真相：源码在 GitHub 本来就公开免费下载，他卖的「源码」就是从上面打包下来的，一分钱成本都没花。",
                rules = listOf(
                    H("官方授权的内部会员版", HighlightTone.CORAL),
                    H("从来没有授权任何网店、个人或 QQ 群卖会员", HighlightTone.CORAL),
                    H("没有会员系统", HighlightTone.TEAL),
                    H("整理资源和教程辛苦费", HighlightTone.AMBER),
                    H("利用信息差收你钱就是变相倒卖", HighlightTone.CORAL),
                    H("破解版 / 解锁版", HighlightTone.AMBER),
                    H("所有功能本来就是全解锁的", HighlightTone.TEAL),
                    H("广告 SDK、恶意代码或盗号木马", HighlightTone.CORAL),
                    H("源码在 GitHub 本来就公开免费下载", HighlightTone.BLUE),
                ),
            )
            SectionTitle("懂一点开源协议：你能拿回自己的主动权")
            HighlightedText(
                text = "糯糯基于 GNU AGPL-3.0 开源，因为核心引擎 YunX 也是 AGPL-3.0，所以大家要一直把完整源码公开下去。\n顺便说明一个容易被误解的点：在 GPL / AGPL 规则里，「收工本费复制一份」本身并不是绝对禁止的；真正坑人的是这些商家冒充官方、谎称有独占会员权限、隐瞒这是免费开源软件，而且改完代码闭源卖还不给源码。遇到改了代码拿去卖的，你作为拿到软件的人有权要求他免费提供对应版本的完整源代码。\n如果你是单纯自己从官方下载了，分享给别人、发到免费交流群里，完全没问题，我们欢迎；只要别拿它冒充收费商品骗人就行。",
                rules = listOf(
                    H("GNU AGPL-3.0", HighlightTone.BLUE),
                    H("完整源码公开", HighlightTone.BLUE),
                    H("冒充官方、谎称有独占会员权限", HighlightTone.CORAL),
                    H("闭源卖还不给源码", HighlightTone.CORAL),
                    H("有权要求他免费提供对应版本的完整源代码", HighlightTone.TEAL),
                    H("发到免费交流群里，完全没问题", HighlightTone.TEAL),
                    H("只要别拿它冒充收费商品骗人就行", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("怎么确认你装的是正版安装包？")
            HighlightedText(
                text = "第一，看下载地址：只认 GitHub 仓库 Moirania/nuonuo-parse 的 Releases 页面，或者作者本人在 QQ 群、视频里直接给的 GitHub 链接。其它网盘转存链接、下载站链接都别信。\n第二，看应用内信息：打开「设置 → 关于糯糯」能看到版本号；1.0.0 早期旧包已经从发布页移除，新版本都会经过同一套作者证书签名，可以直接覆盖安装。\n第三，看有没有广告与充值入口：正版没有任何开屏广告、没有支付页面、没有让你激活或输入兑换码的窗口。只要装上的包一上来就要你充值开会员，立刻卸载，并用下面的官方链接重新下载。",
                rules = listOf(
                    H("Moirania/nuonuo-parse", HighlightTone.BLUE),
                    H("Releases 页面", HighlightTone.BLUE),
                    H("关于糯糯", HighlightTone.PRIMARY),
                    H("同一套作者证书签名", HighlightTone.TEAL),
                    H("没有任何开屏广告、没有支付页面", HighlightTone.TEAL),
                    H("立刻卸载", HighlightTone.CORAL),
                ),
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
                    H("提取码", HighlightTone.CORAL),
                ),
            )
            SectionTitle("2. 支持哪些链接？不同链接走哪个引擎？")
            HighlightedText(
                text = "网盘与代码托管：夸克、UC、迅雷、百度、139 云盘、123 云盘、115 网盘、光鸭云盘、蓝奏云优享版、蓝奏云，以及 GitHub、CNB（cnb.cool）、Gitee（gitee.com）公开仓库的目录 / Release 附件 / 文件直链与 README 渲染，还有城通网盘（ctfile.com）分享链接解析。这些优先走 YunX 解析内核或官方公开接口，下载均不套 GitHub 镜像。\n\nGitee 说明：支持仓库根 / tree 目录逐层浏览（目录 JSON 走网页公开接口，绕开匿名 api/v5 403 限流）、单文件 raw 与 Release 附件下载（最新版 / 预发布徽章与分页）、README Markdown 渲染；在设置页配置 Gitee 私人令牌后会优先走官方 api/v5。Gitee 官方源码 zip 打包页有图形验证码，所以列表里不提供源码 zip 一键下载。\n\n城通网盘说明：支持 f / file / d / dir / l / list / s / share 分享链接，提取码可放在 ?p= 参数、?passcode= 参数或随文案的「访问密码：xxxx」一起粘贴。带密码分享触发官方安全校验时，手机会在本地自动计算官方 ALTCHA（PBKDF2）工作量证明，不经第三方服务器；支持文件夹逐层浏览、多选与整文件夹递归批量下载。城通直链有有效期，且免费通道速度由城通官方策略限制（部分链接官方限速约 30KB/s），签名链接限制同时连接数不超过 2，糯糯已自动把城通下载线程收敛到 2 以内。\n\n视频与图文：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号。这些走 YunX 引擎。抖音图文、快手图集与 TikTok 图片帖的结果页还支持「图文合成轮播视频」：按图片顺序每张停留 2.5 秒，用手机本地 MediaCodec 编码 H.264 + AAC 的 MP4，可自选是否混入作品原声，保存到 Download/糯糯/，不依赖 ffmpeg 或第三方服务器。\n\n通用网站（yt-dlp 引擎）：YouTube、X（推特）、TikTok、Instagram（首页支持平台区展示对应官方品牌图标）以及 yt-dlp 支持的上千个网站。不是上面认识的链接，糯糯会自动交给 yt-dlp。\n\n明确不支持：Telegram、磁力链接与 BT 种子下载仍不支持。粘贴 magnet: 种子链接或 t.me 链接时，软件会直接给出「暂不支持」的中文提示，不会硬塞进 yt-dlp 报一堆看不懂的错误。",
                rules = listOf(
                    H("YunX", HighlightTone.PRIMARY),
                    H("Gitee（gitee.com）公开仓库", HighlightTone.TEAL),
                    H("城通网盘（ctfile.com）", HighlightTone.TEAL),
                    H("不套 GitHub 镜像", HighlightTone.TEAL),
                    H("私人令牌", HighlightTone.BLUE),
                    H("图形验证码", HighlightTone.AMBER),
                    H("不提供源码 zip 一键下载", HighlightTone.AMBER),
                    H("访问密码：xxxx", HighlightTone.CORAL),
                    H("本地自动计算官方 ALTCHA（PBKDF2）工作量证明", HighlightTone.TEAL),
                    H("不经第三方服务器", HighlightTone.BLUE),
                    H("官方策略限制", HighlightTone.CORAL),
                    H("收敛到 2 以内", HighlightTone.AMBER),
                    H("yt-dlp", HighlightTone.BLUE),
                    H("上千个网站", HighlightTone.BLUE),
                    H("明确不支持", HighlightTone.CORAL),
                    H("Telegram、磁力链接与 BT 种子下载仍不支持", HighlightTone.CORAL),
                    H("暂不支持", HighlightTone.CORAL),
                    H("官方品牌图标", HighlightTone.BLUE),
                ),
            )
            SectionTitle("3. 为什么要登录账号？怎么登录？")
            HighlightedText(
                text = "很多网盘不登录就不给直链，或者只给很慢的游客通道。B站等平台不登录只能拿到标清画质。\n\n在「设置 → 网盘账号 / 视频平台账号」里点对应平台，就会打开官方网页登录页（或扫码、短信、账号密码、手动填 Cookie，和 YunX 的登录方式一致）。登录凭证只保存在你手机本地的数据库里，不会上传到任何服务器。\n\n如果解析时提示「未登录」或「请先登录」，报错卡片和详情页上的提示是可以直接点的，点一下就能跳到对应平台的登录页。登录好后回来点「重试」即可。\n\n已登录的平台点进去可以管理多个账号：设主账号、改备注、退出单个账号或添加新账号。\n\n设置页另有「代码托管与扩展平台登录」区：支持 GitHub（Personal Access Token）、CNB（cnb.cool 访问令牌）、Gitee（私人令牌）与城通网盘（网页登录后的 session_token）。进入页面可一键打开官方令牌创建页、粘贴后点「验证并保存」在线核验身份，验证通过才写入本机；令牌用密码框掩码输入、不会完整回显也不会写日志，可随时点「退出登录（清除本机令牌）」删除。",
                rules = listOf(
                    H("官方网页登录页", HighlightTone.PRIMARY),
                    H("只保存在你手机本地的数据库里，不会上传到任何服务器", HighlightTone.TEAL),
                    H("提示是可以直接点的", HighlightTone.BLUE),
                    H("点一下就能跳到对应平台的登录页", HighlightTone.BLUE),
                    H("设主账号、改备注、退出", HighlightTone.AMBER),
                    H("GitHub（Personal Access Token）", HighlightTone.BLUE),
                    H("CNB（cnb.cool 访问令牌）", HighlightTone.TEAL),
                    H("Gitee（私人令牌）", HighlightTone.TEAL),
                    H("session_token", HighlightTone.VIOLET),
                    H("验证并保存", HighlightTone.PRIMARY),
                    H("退出登录（清除本机令牌）", HighlightTone.CORAL),
                    H("YunX", HighlightTone.TEAL),
                    H("Cookie", HighlightTone.VIOLET),
                    H("官方", HighlightTone.PRIMARY),
                    H("重试", HighlightTone.TEAL),
                    H("退出单个账号", HighlightTone.BLUE),
                    H("设主账号", HighlightTone.VIOLET),
                    H("不会上传", HighlightTone.TEAL),
                    H("只保存在", HighlightTone.BLUE),
                    H("扫码、短信、账号密码、手动填 Cookie", HighlightTone.TEAL),
                ),
            )
            SectionTitle("4. YouTube / X 等国外网站要注意什么？")
            HighlightedText(
                text = "国内直连一般打不开 YouTube、X、TikTok，需要先在自己手机上开启可用的代理 / VPN 网络（按规则分流即可，糯糯会走系统网络）。部分网站的高清格式或会员内容还要求提供登录 Cookie，否则可能返回「需要登录」或「格式不可用」。另外内置 yt-dlp 运行时只打包了 arm64-v8a，极老旧的 32 位手机装不上。",
                rules = listOf(
                    H("需要先在自己手机上开启可用的代理 / VPN 网络", HighlightTone.CORAL),
                    H("登录 Cookie", HighlightTone.BLUE),
                    H("arm64-v8a", HighlightTone.AMBER),
                    H("yt-dlp", HighlightTone.BLUE),
                    H("Cookie", HighlightTone.VIOLET),
                    H("代理 / VPN", HighlightTone.VIOLET),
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
                    H("Download/糯糯/", HighlightTone.CORAL),
                    H("点「所在目录」", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("6. 常见问题与合规提醒")
            HighlightedText(
                text = "解析失败：先检查链接有没有被截断、提取码对不对；网盘类检查账号是否登录；国外网站检查网络；再试试通用引擎。\n下载没速度：不同网盘对非会员限速明显，登录大号会员账号通常会好很多；也可以在设置里调大下载线程数。线程档位只对内置分片下载器生效：迅雷固定 8 线程、城通最多 2 线程，磁力 / BT 与 Gopeed 引擎任务不跟随此档位，百度 P2P 使用独立并发设置，HLS 与不支持 Range 的地址退化为单连接；完整清单见设置页「各平台线程支持说明」。\n版权与合规：糯糯仅供个人学习与备份使用，请不要下载、转存或传播盗版、涉密或侵犯他人权益的内容，下载内容的版权归原权利人所有。",
                rules = listOf(
                    H("先检查链接有没有被截断、提取码对不对", HighlightTone.PRIMARY),
                    H("检查账号是否登录", HighlightTone.BLUE),
                    H("仅供个人学习与备份使用", HighlightTone.AMBER),
                    H("请不要下载、转存或传播盗版、涉密或侵犯他人权益的内容", HighlightTone.CORAL),
                    H("提取码", HighlightTone.CORAL),
                    H("下载线程数", HighlightTone.CORAL),
                    H("版权与合规", HighlightTone.AMBER),
                ),
            )
            Spacer(Modifier.height(4.dp))
                        SectionTitle("7. 网盘文件夹预览和下载（和 YunX 一模一样）")
            HighlightedText(
                text = "网盘分享链接解析出来后，现在直接用 YunX 原版的文件夹详情页：\n· 像逛自己网盘一样一层层点进子文件夹，顶部有面包屑路径，返回上一级、记住每个文件夹滑到的位置；\n· 文件多时点顶部搜索框，只搜当前这个目录里的文件名；\n· 点「多选」勾选多个文件，底部一次批量下载；文件夹菜单可以下载整个文件夹、把文件夹转存到自己网盘；\n· 点单个文件会弹出 YunX 原版操作面板：「下载」会拉出原版下载直链弹窗（里面有复制链接、分享直链和开始下载），「在线预览」直接在线看内容，「转存到网盘」让你挑选自己网盘里的目标文件夹（转存需要先登录对应网盘账号），还能「添加至收藏」。\n· 在线预览支持：图片（左右滑动翻页、双指缩放）、视频和音频（流式播放，音视频分离格式也会合并声音播放，不用先下载完）、TXT 与代码文本、Markdown 渲染。\n· GitHub、CNB（cnb.cool）与 Gitee（gitee.com）公开仓库页支持目录浏览、Releases 徽章与附件下载、README Markdown 渲染和「下拉刷新」当前目录（根目录含「代码」与「Releases」两个文件夹；CNB 额外提供源码 zip，Gitee 与 CNB 下载走各自官方直链）。",
                rules = listOf(
                    H("和 YunX 一模一样", HighlightTone.PRIMARY),
                    H("YunX 原版的文件夹详情页", HighlightTone.TEAL),
                    H("面包屑路径", HighlightTone.BLUE),
                    H("记住每个文件夹滑到的位置", HighlightTone.TEAL),
                    H("只搜当前这个目录里的文件名", HighlightTone.BLUE),
                    H("批量下载", HighlightTone.AMBER),
                    H("下载整个文件夹", HighlightTone.AMBER),
                    H("分享直链", HighlightTone.TEAL),
                    H("转存到网盘", HighlightTone.PRIMARY),
                    H("双指缩放", HighlightTone.BLUE),
                    H("流式播放", HighlightTone.BLUE),
                    H("合并声音播放", HighlightTone.TEAL),
                    H("Markdown 渲染", HighlightTone.VIOLET),
                    H("下拉刷新", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("8. 视频文案一键复制：自动忽略 #视频标签")
            HighlightedText(
                text = "解析出视频或图文后（无论是抖音、快手、小红书还是 yt-dlp 支持的网站），结果卡片上都有一个醒目的「复制文案（自动去#标签）」按钮。\n点一下会发生什么：\n1. 自动把简介末尾或者混在正文里的 #视频标签、#搞笑、#日常分享 这类 # 话题词全部剔除，也能认全角 ＃ 和小红书常见的 #话题[话题]# 格式；\n2. 把删完标签后留下的多余空格和空行收拾干净，但正文原本的换行原样保留；\n3. 如果文案是 C# 代码这类英文字母紧挨着 # 的写法，不会误删；\n4. 复制完成底部会弹提示，告诉你这次帮你去掉了几个标签。\n主按钮下方是一排统一尺寸、严格居中的矢量图标按钮（不再是挤在一起的黄色文字胶囊）：依次是「复制标题」「分享文案」「分享直链」，下方附有一行小字标明顺序，点图标就能直接用。若标题和正文完全相同，正文不会重复显示第二遍；下载文件名也会自动去掉 #话题标签。",
                rules = listOf(
                    H("复制文案（自动去#标签）", HighlightTone.PRIMARY),
                    H("#视频标签", HighlightTone.CORAL),
                    H("全部剔除", HighlightTone.TEAL),
                    H("正文原本的换行原样保留", HighlightTone.TEAL),
                    H("C#", HighlightTone.BLUE),
                    H("不会误删", HighlightTone.TEAL),
                    H("去掉几个标签", HighlightTone.AMBER),
                    H("矢量图标按钮", HighlightTone.BLUE),
                    H("不会重复显示第二遍", HighlightTone.TEAL),
                    H("自动去掉 #话题标签", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("9. 特色工具箱（在首页输入框下方）")
            HighlightedText(
                text = "· 链接转直链分享：把一个视频网页链接粘贴进去，糯糯用 yt-dlp 解析出真实的 mp4、m3u8 或音频直链。每条直链右侧是四个统一居中的矢量图标按钮，从左到右依次是：复制、分享、二维码、下载（浅灰圆角底，不再是一排黄色文字按钮）。二维码可以点开放大、直接保存到相册，朋友拿手机扫一下就拿到链接。\n  注意：直链一般带临时签名参数，几小时甚至几分钟后就会过期；还有的网站校验 Referer 防盗链，直接甩链接给别的播放器可能提示 403。分享前建议优先选带「含声音」的 MP4 格式；点「分享」图标后软件还会弹出提醒，请务必转告对方尽快下载；只标「仅视频轨(无声)」的是纯画面轨，不含声音。\n· 批量解析链接：一次粘贴多条视频链接（一次最多 30 条），自动排队逐个解析，最后能一键「复制全部直链」或「分享全部」。\n· 识别二维码：点一下从相册挑一张二维码图片，自动读出里面的网址填到输入框。支持普通方形二维码和深色反色码；微信圆形小程序码识别不了。\n· 网页资源嗅探：遇到糯糯没有专门适配的网站，粘贴网页地址，软件先读网页源码里的视频配置，再在后台开一个隐形浏览器拦截播放器发出的网络请求（约 18 秒），把找到的 mp4 / m3u8 列出来供你复制或下载。网页嗅探不解 DRM：受 Widevine 等 DRM 版权加密、滑块验证码拦住的网站无法破解，只能提取网页公开请求的普通媒体地址。",
                rules = listOf(
                    H("链接转直链分享", HighlightTone.PRIMARY),
                    H("保存到相册", HighlightTone.TEAL),
                    H("几小时甚至几分钟后就会过期", HighlightTone.AMBER),
                    H("Referer 防盗链", HighlightTone.AMBER),
                    H("含声音", HighlightTone.TEAL),
                    H("仅视频轨(无声)", HighlightTone.CORAL),
                    H("批量解析链接", HighlightTone.PRIMARY),
                    H("最多 30 条", HighlightTone.AMBER),
                    H("识别二维码", HighlightTone.BLUE),
                    H("微信圆形小程序码识别不了", HighlightTone.CORAL),
                    H("网页资源嗅探", HighlightTone.PRIMARY),
                    H("源码", HighlightTone.BLUE),
                    H("网络请求", HighlightTone.BLUE),
                    H("DRM 版权加密", HighlightTone.CORAL),
                    H("无法破解", HighlightTone.CORAL),
                    H("网页嗅探不解 DRM", HighlightTone.CORAL),
                    H("四个统一居中的矢量图标按钮", HighlightTone.BLUE),
                    H("提醒对方尽快下载", HighlightTone.AMBER),
                ),
            )
            SectionTitle("10. 字幕、封面、清晰度与合集选集")
            HighlightedText(
                text = "· 字幕：yt-dlp 解析出字幕的视频会多出「字幕与封面」卡片。点「下载 SRT」会自动把网页常见的 WebVTT 字幕转换成几乎所有播放器都认识的 .srt 字幕，保存到 Download/糯糯/字幕/ 文件夹（Android 10 以上直接写入，无需申请存储权限）。\n· 封面：同一张卡片里的「下载封面」直接把高清原封面存进 Download/糯糯/。\n· 清晰度与编码：在「设置 → 通用解析（yt-dlp）与特色工具」里可以把默认清晰度设为 1080P、720P 等，也可以开关「优先 H.264（MP4）视频编码」，提高手机本地合轨和系统播放器播放的兼容性。\n· 合集、播放列表：解析到播放列表或合集时，列表上方可以搜标题、全选当前搜索结果、反选，然后点「批量解析所选」一次性把勾选的条目解析成直链。",
                rules = listOf(
                    H("字幕与封面", HighlightTone.PRIMARY),
                    H("WebVTT", HighlightTone.BLUE),
                    H(".srt", HighlightTone.TEAL),
                    H("Download/糯糯/字幕/", HighlightTone.BLUE),
                    H("无需申请存储权限", HighlightTone.TEAL),
                    H("Download/糯糯/", HighlightTone.BLUE),
                    H("设置 → 通用解析（yt-dlp）与特色工具", HighlightTone.AMBER),
                    H("优先 H.264（MP4）视频编码", HighlightTone.PRIMARY),
                    H("全选当前搜索结果", HighlightTone.BLUE),
                    H("批量解析所选", HighlightTone.TEAL),
                ),
            )
            SectionTitle("11. 国外网站要登录？导入 Cookie 和更新内核")
            HighlightedText(
                text = "· 导入 Cookie：YouTube、X、TikTok 偶尔会弹「请先登录」或人机验证。去电脑浏览器安装 Get cookies.txt LOCALLY 这类扩展，在你已登录的网站页面上导出 cookies.txt 文件；然后回手机点首页的「Cookie 导入」（或设置里的同名入口），选择这个文件即可。也可以直接粘贴 Cookie 字符串存为请求头。\n· 这些 Cookie 保存在你手机私有目录里，跟网盘账号 Cookie 互不影响，点「清空全部 yt-dlp Cookie」就能一键删除。\n· 内核在线更新：网站播放器经常改版，内置 yt-dlp 用久了可能解析不了新页面。点「解析内核更新」会查询 PyPI 官方源的最新稳定版 yt-dlp，下载时严格核对 SHA-256 哈希，装完立即生效；万一下载或加载异常会自动回退到软件内置的安全内核，你也可以随时手动「恢复为 APK 内置版本」。\n· 通用解析失败页面现在也加了「更新 yt-dlp 内核后再重试」按钮，网站一改版，先试它最管用。",
                rules = listOf(
                    H("请先登录", HighlightTone.CORAL),
                    H("人机验证", HighlightTone.CORAL),
                    H("Get cookies.txt LOCALLY", HighlightTone.BLUE),
                    H("cookies.txt", HighlightTone.BLUE),
                    H("Cookie 导入", HighlightTone.TEAL),
                    H("保存在你手机私有目录里", HighlightTone.TEAL),
                    H("清空全部 yt-dlp Cookie", HighlightTone.AMBER),
                    H("PyPI 官方源", HighlightTone.BLUE),
                    H("严格核对 SHA-256 哈希", HighlightTone.TEAL),
                    H("立即生效", HighlightTone.TEAL),
                    H("自动回退到软件内置的安全内核", HighlightTone.PRIMARY),
                    H("恢复为 APK 内置版本", HighlightTone.PRIMARY),
                    H("更新 yt-dlp 内核后再重试", HighlightTone.AMBER),
                ),
            )
            SectionTitle("12. 自动更新、图标按钮与全面屏手势返回")
            HighlightedText(
                text = "· 更新检测：默认每次打开软件自动检查一次 GitHub 上 Moirania/nuonuo-parse 的最新 Release。有新版本时首页顶部会出现「发现新版本」横幅，点进去看更新内容，下载时核对 GitHub SHA-256 和签名证书一致后才调起安装。GitHub 太慢可以点「镜像加速下载」；不想升级某个版本可以点「跳过此版本」。设置里可以关掉自动检查或随时手动检查。「更新内容」卡片支持 Markdown 渲染（标题、加粗、列表、代码块和链接按排版显示），不再是一整段纯文本。\n· 图标按钮规范：下载页右上角是三个 40dp 统一尺寸、严格居中的矢量图标按钮——全部暂停、全部继续、清空列表（红色删除图标），点按会弹确认框或底部提示；任务卡片尾部也是暂停/继续/重新下载与删除图标。首页「特色工具」右上角的 Cookie 导入（钥匙）、解析内核更新、检查应用更新同样改成了 36dp 圆角浅底图标按钮，不再用黄色文字胶囊。深色模式下 GitHub 和 X 的黑色图标会自动反白，不会黑成一团看不清。\n· 全面屏手势返回：从屏幕边缘往里滑返回时，软件会按轻重顺序处理——先关弹窗和全屏预览，多选时先退出多选，在网盘子文件夹里先退回上一级目录，在「下载」或「设置」标签页先切回「解析」首页；只有在解析首页空闲时继续滑返回，才会提示「再按一次退出糯糯」，2 秒内再滑一次才退出，不会再毫无提示地被直接退出。正在下载的任务在后台照常跑，不受影响。",
                rules = listOf(
                    H("Moirania/nuonuo-parse", HighlightTone.BLUE),
                    H("发现新版本", HighlightTone.TEAL),
                    H("核对 GitHub SHA-256 和签名证书一致", HighlightTone.TEAL),
                    H("镜像加速下载", HighlightTone.BLUE),
                    H("跳过此版本", HighlightTone.AMBER),
                    H("全部暂停", HighlightTone.AMBER),
                    H("全部继续", HighlightTone.TEAL),
                    H("清空列表", HighlightTone.CORAL),
                    H("图标按钮规范", HighlightTone.BLUE),
                    H("自动反白", HighlightTone.TEAL),
                    H("先关弹窗和全屏预览", HighlightTone.BLUE),
                    H("先退出多选", HighlightTone.BLUE),
                    H("先退回上一级目录", HighlightTone.BLUE),
                    H("再按一次退出糯糯", HighlightTone.PRIMARY),
                    H("2 秒内再滑一次才退出", HighlightTone.CORAL),
                    H("在后台照常跑，不受影响", HighlightTone.TEAL),
                ),
            )
            SectionTitle("13. 支持 / 未集成进手机包的功能边界（请知悉）")
            HighlightedText(
                text = "· Telegram、磁力链接与 BT 种子下载仍不支持：糯糯没有内置 BT 下载内核，也不内置 Telegram 客户端；粘贴这类链接会直接提示暂不支持，请改用专用工具。\n· link-downloader 的桌面级功能没有塞进手机包：弹幕烧录进视频、本地 BT 引擎、直播录制、Telegram MTProto 客户端、Google Drive 网盘备份、AI 助手这些偏电脑端的功能都没有移植进来。手机包集成的是直链分享、二维码生成/识别、批量解析、网页嗅探、Cookie 导入、清晰度偏好、字幕转 SRT 与封面下载、内核在线更新。\n· 网页嗅探不解 DRM：只能找出网页公开请求的普通 mp4 / m3u8 地址，无法破解 Widevine 等 DRM 加密流。\n· 直链有时效与防盗链：链接常带几分钟到数小时的临时签名，或校验 Referer、User-Agent 和 IP。分享后请提醒对方尽快下载（点分享按钮也会弹提示提醒），过期重新解析即可。",
                rules = listOf(
                    H("Telegram、磁力链接与 BT 种子下载仍不支持", HighlightTone.CORAL),
                    H("弹幕烧录进视频", HighlightTone.AMBER),
                    H("本地 BT 引擎", HighlightTone.AMBER),
                    H("直播录制", HighlightTone.AMBER),
                    H("Telegram MTProto", HighlightTone.CORAL),
                    H("Google Drive 网盘备份", HighlightTone.AMBER),
                    H("AI 助手", HighlightTone.VIOLET),
                    H("没有塞进手机包", HighlightTone.CORAL),
                    H("网页嗅探不解 DRM", HighlightTone.CORAL),
                    H("Widevine", HighlightTone.CORAL),
                    H("直链有时效与防盗链", HighlightTone.AMBER),
                    H("分享后请提醒对方尽快下载", HighlightTone.TEAL),
                ),
            )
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
                    H("本来该上高二", HighlightTone.PRIMARY),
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
                    H("出生时被当成男孩", HighlightTone.CORAL),
                    H("到了青春期", HighlightTone.BLUE),
                    H("不合身、又脱不下来的衣服里", HighlightTone.VIOLET),
                    H("被当男孩使唤会觉得难受", HighlightTone.PRIMARY),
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
                    H("像脑子里一直罩着一层灰蒙蒙的玻璃", HighlightTone.CORAL),
                    H("连起来洗个脸都要跟自己斗争半天", HighlightTone.AMBER),
                    H("脑子像锈住了一样", HighlightTone.TEAL),
                    H("伤害自己的事", HighlightTone.BLUE),
                    H("定期去复诊", HighlightTone.VIOLET),
                    H("精神疾病跟高血压、糖尿病一样", HighlightTone.PRIMARY),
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
                    H("白天黑夜经常颠倒", HighlightTone.AMBER),
                    H("手机里也没人说话", HighlightTone.TEAL),
                    H("状态不好、手抖或者脑子发懵", HighlightTone.BLUE),
                    H("翻遍列表也不知道发给谁", HighlightTone.VIOLET),
                    H("真的会高兴很久", HighlightTone.PRIMARY),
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
                    H("免费开源", HighlightTone.CORAL),
                    H("心意", HighlightTone.AMBER),
                    H("奶茶", HighlightTone.TEAL),
                    H("零花钱也紧巴巴的", HighlightTone.CORAL),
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
                    H("医院精神科看看", HighlightTone.AMBER),
                    H("全国心理援助热线是 12356", HighlightTone.TEAL),
                    H("也谢谢你来用我写的糯糯", HighlightTone.AMBER),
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
                    H("使用反馈群 1", HighlightTone.BLUE),
                    H("使用反馈群 2", HighlightTone.VIOLET),
                ),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "复制 QQ 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.QQ)) },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "复制群号 1",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP1)) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "加入群聊 1",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP1_URL) } },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "加入群聊 2",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP2_URL) } },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
                        SectionTitle("七、补充几句你可能关心的实在话")
            HighlightedText(
                text = "有人可能会担心：作者是个女孩子，这软件会不会哪天突然不更新了？我只能说，只要我状态还行、脑子不糊涂，我就会接着把它做好。真遇到有事要处理或者去医院复诊、状态差要休息的那几天，回复消息会慢一点，大家别催得太急就行。\n还有人说免费的东西最怕跑路，这点你放心：所有源码都在 GitHub 公开躺着，就算哪天我实在顾不上，懂代码的朋友也能接着维护下去，它不会被谁锁在柜子里变成绝版收费软件。\n如果你在群里看到别人拿我生病的事开玩笑或者造谣，不用帮我吵架，默默点点举报或者告诉我就好，我只想安安心心做软件、好好吃药治病。",
                rules = listOf(
                    H("接着把它做好", HighlightTone.TEAL),
                    H("去医院复诊", HighlightTone.BLUE),
                    H("回复消息会慢一点", HighlightTone.AMBER),
                    H("所有源码都在 GitHub 公开", HighlightTone.BLUE),
                    H("不会被谁锁在柜子里变成绝版收费软件", HighlightTone.TEAL),
                    H("不用帮我吵架", HighlightTone.VIOLET),
                    H("好好吃药治病", HighlightTone.PRIMARY),
                ),
            )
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
                    H("免费开源", HighlightTone.CORAL),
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
                    H("永久免费", HighlightTone.PRIMARY),
                    H("开源免费", HighlightTone.AMBER),
                    H("Download/糯糯/", HighlightTone.CORAL),
                    H("Cookie", HighlightTone.VIOLET),
                    H("只保存在", HighlightTone.BLUE),
                    H("本机", HighlightTone.VIOLET),
                    H("GitHub", HighlightTone.CORAL),
                ),
                )
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                Text("开源致谢", style = MiuixTheme.textStyles.subtitle)
                HighlightedText(
                    text = "· YunX（云析）— CYQawa：解析引擎、下载引擎、原版网盘/视频登录逻辑与界面源码（AGPL-3.0）。本软件的登录页与账号管理直接移植自 YunX 源码。\n· link-downloader — MoyerZhang-Claude：yt-dlp 通用引擎集成思路与平台参考（GPL-3.0）。\n· yt-dlp / yt-dlp-ejs：通用网站视频解析核心（Unlicense / MIT / ISC）。\n· Chaquopy 与 Python：在 Android 内运行 Python 3.13（MIT / PSF）。\n· Miuix — compose-miuix-ui contributors：HyperOS 风格界面组件库（Apache-2.0）。\n· Gopeed：引擎内集成的下载内核桥接。\n· Maple Mono CN — The Maple Mono Project Authors：界面默认等宽字体（SIL OFL 1.1，内置常用汉字子集以减小体积）。\n· Media3（ExoPlayer）：YunX 原版在线视频与音频流式预览播放器（Apache-2.0）。\n· Coil 3：预览页图片加载组件（Apache-2.0）。\n· multiplatform-markdown-renderer：README、Markdown 文本预览与软件更新内容渲染（Apache-2.0）。\n· ZXing（Zebra Crossing）：二维码识别与二维码生成（Apache-2.0）。",
                    rules = listOf(
                        H("YunX（云析）", HighlightTone.PRIMARY),
                        H("直接移植自 YunX 源码", HighlightTone.TEAL),
                        H("link-downloader", HighlightTone.BLUE),
                        H("yt-dlp", HighlightTone.BLUE),
                        H("Chaquopy", HighlightTone.VIOLET),
                        H("Miuix", HighlightTone.AMBER),
                        H("Maple Mono CN", HighlightTone.TEAL),
                    H("YunX", HighlightTone.TEAL),
                    H("AGPL", HighlightTone.PRIMARY),
                    H("GitHub", HighlightTone.CORAL),
                    H("Media3", HighlightTone.PRIMARY),
                    H("Coil 3", HighlightTone.CORAL),
                    H("ZXing", HighlightTone.AMBER),
                    H("Maple Mono", HighlightTone.TEAL),
                ),
                )
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                SectionTitle("功能与引擎架构一览")
                HighlightedText(
                    text = "· 网盘与代码仓库解析：夸克、UC、迅雷、百度、139 云盘、123 云盘、115 网盘、光鸭云盘、蓝奏云优享版、蓝奏云等网盘底层移植自 YunX（云析）；另支持 GitHub、CNB（cnb.cool，公开仓库）、Gitee（gitee.com，公开仓库）目录 / 文件 / Release 附件 / README 解析，以及城通网盘（ctfile.com）分享目录浏览与直链下载。设置页提供 GitHub / CNB / Gitee / 城通令牌登录入口，更新弹窗更新内容支持 Markdown 渲染。\n· 视频与图文解析：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号走 YunX 专用解析器；YouTube、X、TikTok、Instagram 等上千个其他网站自动交给内置 yt-dlp（Python 3.13 + Chaquopy 运行，支持在线更新内核与 cookies.txt 导入）。\n· 特色工具：视频文案一键去 # 话题标签复制、网页链接解析成直链并生成二维码分享、批量链接解析、相册二维码识别、网页资源嗅探、字幕转 SRT 与封面下载。\n· 图文合成视频：抖音图文、快手图集、TikTok 图片帖可按图片顺序轮播，用手机本地 MediaCodec 编码 H.264 + AAC 的 MP4，可自选是否带作品原声，保存到 Download/糯糯/。\n· 下载与保存：内置分片下载器与 Gopeed 下载内核协同，支持断点续传、多任务并发、自定义线程与限速；设置页提供「各平台线程支持说明」完整清单；文件统一保存在 Download/糯糯/，支持软件内看图、直接调起外部应用打开和跳转所在目录。",
                    rules = listOf(
                        H("YunX（云析）", HighlightTone.PRIMARY),
                        H("原版界面源码", HighlightTone.TEAL),
                        H("yt-dlp", HighlightTone.BLUE),
                        H("Python 3.13 + Chaquopy", HighlightTone.BLUE),
                        H("在线更新内核", HighlightTone.AMBER),
                        H("cookies.txt", HighlightTone.AMBER),
                        H("去 # 话题标签复制", HighlightTone.PRIMARY),
                        H("直链并生成二维码分享", HighlightTone.TEAL),
                        H("网页资源嗅探", HighlightTone.VIOLET),
                        H("断点续传", HighlightTone.BLUE),
                        H("Download/糯糯/", HighlightTone.BLUE),
                    H("YunX", HighlightTone.TEAL),
                    H("GitHub", HighlightTone.CORAL),
                ),
                )
                                SectionTitle("未集成进手机包的功能与边界")
                HighlightedText(
                    text = "· Telegram、磁力链接与 BT 种子下载仍不支持。\n· link-downloader 的弹幕烧录、本地 BT 引擎、直播录制、Telegram MTProto、Google Drive 备份、AI 助手属于桌面级功能，没有塞进手机包。\n· 网页嗅探不解 DRM（无法破解 Widevine 等加密流）。\n· 直链有时效与防盗链，分享后请提醒对方尽快下载。",
                    rules = listOf(
                        H("Telegram、磁力链接与 BT 种子下载仍不支持", HighlightTone.CORAL),
                        H("弹幕烧录", HighlightTone.AMBER),
                        H("本地 BT 引擎", HighlightTone.AMBER),
                        H("直播录制", HighlightTone.AMBER),
                        H("Telegram MTProto", HighlightTone.CORAL),
                        H("Google Drive 备份", HighlightTone.AMBER),
                        H("AI 助手", HighlightTone.VIOLET),
                        H("桌面级功能", HighlightTone.CORAL),
                        H("网页嗅探不解 DRM", HighlightTone.CORAL),
                        H("直链有时效与防盗链", HighlightTone.AMBER),
                        H("提醒对方尽快下载", HighlightTone.TEAL),
                    ),
                )
SectionTitle("权限用在哪里")
                HighlightedText(
                    text = "· 网络与网络状态：访问各平台接口解析链接、下载文件。\n· 前台服务与通知：让你锁屏切后台时下载任务不中断，并在通知栏显示实时进度和速度。\n· 文件写入：把下载的文件保存到公共 Download/糯糯/ 目录（Android 10 及以上通过系统媒体库接口写入，无需存储权限）。\n· 安装应用（REQUEST_INSTALL_PACKAGES）：仅当你主动点击「检查更新 → 下载并安装」且安装包通过 SHA-256 与签名一致性校验后，调起系统安装器升级糯糯自己，不会静默安装任何东西。\n· 系统相册选图：只在点「识别二维码」「导入主题图片」时读取你主动选中的那一张图片，不会读取整个相册。",
                    rules = listOf(
                        H("网络与网络状态", HighlightTone.BLUE),
                        H("前台服务与通知", HighlightTone.TEAL),
                        H("锁屏切后台时下载任务不中断", HighlightTone.TEAL),
                        H("无需存储权限", HighlightTone.TEAL),
                        H("安装应用（REQUEST_INSTALL_PACKAGES）", HighlightTone.AMBER),
                        H("通过 SHA-256 与签名一致性校验后", HighlightTone.TEAL),
                        H("不会静默安装任何东西", HighlightTone.PRIMARY),
                        H("不会读取整个相册", HighlightTone.TEAL),
                    H("Download/糯糯/", HighlightTone.CORAL),
                ),
                )
                SectionTitle("开源许可证")
                HighlightedText(
                    text = "糯糯采用 GNU AGPL v3.0 或更高版本开源。你可以修改它并分发修改版，但必须同样以 AGPL 协议公开源码并保留版权声明。",
                    rules = listOf(H("GNU AGPL v3.0", HighlightTone.BLUE), H("公开源码并保留版权声明", HighlightTone.PRIMARY),
                    H("AGPL", HighlightTone.PRIMARY),
                ),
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
                    H("群 1 群号", HighlightTone.PRIMARY),
                    H("群 2 群号", HighlightTone.CORAL),
                    H("两个群都是使用反馈交流群", HighlightTone.AMBER),
                    H("单聊", HighlightTone.TEAL),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "复制群 1 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP1)) },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "复制群 2 号",
                    onClick = { clipboard.setText(AnnotatedString(AuthorContacts.GROUP2)) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "加入群聊 1",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP1_URL) } },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "加入群聊 2",
                    onClick = { runCatching { uriHandler.openUri(AuthorContacts.GROUP2_URL) } },
                    modifier = Modifier.weight(1f),
                )
            }
                        SectionTitle("群里聊什么、怎么反馈最有效？")
            HighlightedText(
                text = "这两个群都是免费的使用交流与问题反馈群，没有进群费，也不用给群主交一分钱。\n报 bug 建议直接发四样东西：① 你装的软件版本号（在「关于糯糯」里看）；② 出问题的链接类型（哪个网盘或哪个视频网站，涉及隐私可以只发域名或截图打码）；③ 完整报错提示或截图；④ 手机系统版本（比如澎湃 OS、MIUI、OriginOS、ColorOS）。信息越全，修起来越快。\n进群请先看群公告和群文件里的安装包链接：群文件只用来同步作者自己上传的官方 APK，如果有人在群里私加你说「我给你发破解版 / 付费版」，一律当骗子处理并举报。群里不要发色情、赌博、侵权盗版资源或违法链接，发现会踢群。\n如果 1 群满了或者搜不到，直接加 2 群；二维码提示过期时，搜上面的纯数字群号永远有效。",
                rules = listOf(
                    H("免费的使用交流与问题反馈群", HighlightTone.TEAL),
                    H("没有进群费", HighlightTone.TEAL),
                    H("版本号", HighlightTone.BLUE),
                    H("链接类型", HighlightTone.BLUE),
                    H("完整报错提示或截图", HighlightTone.BLUE),
                    H("手机系统版本", HighlightTone.BLUE),
                    H("官方 APK", HighlightTone.PRIMARY),
                    H("破解版 / 付费版", HighlightTone.CORAL),
                    H("一律当骗子处理并举报", HighlightTone.CORAL),
                    H("色情、赌博、侵权盗版资源或违法链接", HighlightTone.CORAL),
                    H("直接加 2 群", HighlightTone.AMBER),
                    H("搜上面的纯数字群号永远有效", HighlightTone.TEAL),
                ),
            )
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
                    H("免费开源", HighlightTone.CORAL),
                    H("不搞会员", HighlightTone.CORAL),
                    H("不插广告", HighlightTone.AMBER),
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
                    H("完全自愿", HighlightTone.BLUE),
                    H("打赏", HighlightTone.CORAL),
                    H("奶茶", HighlightTone.TEAL),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
                        HighlightedText(
                text = "奶茶也好、咖啡也好，或者一瓶冰可乐都行，只是打个比方说的心意，不是什么消费门槛。\n不会因为你扫了码就多给你什么「隐藏会员」，也不会把没扫码的人挡在功能门外：所有人拿到的都是同一个完整版软件，所有更新对每个人都一样开放。\n这是一笔一次性的自愿心意，不是订阅，更不会自动扣费，你不用每个月惦记着取消什么。扫之前想清楚，量力而行；学生党或者手头紧的朋友真的不用破费，把软件分享给身边同样需要的人，就是帮我最大的忙了。\n如果你已经扫码了，可以在扫码页面的留言里写一句想对我说的话（不写昵称隐私也可以），我闲下来看到每一条都会认真读。",
                rules = listOf(
                    H("奶茶也好、咖啡也好", HighlightTone.VIOLET),
                    H("不是消费门槛", HighlightTone.PRIMARY),
                    H("不会因为你扫了码就多给你什么「隐藏会员」", HighlightTone.TEAL),
                    H("同一个完整版软件", HighlightTone.TEAL),
                    H("一次性", HighlightTone.BLUE),
                    H("不是订阅，更不会自动扣费", HighlightTone.TEAL),
                    H("量力而行", HighlightTone.AMBER),
                    H("真的不用破费", HighlightTone.AMBER),
                    H("分享给身边同样需要的人", HighlightTone.PRIMARY),
                    H("每一条都会认真读", HighlightTone.VIOLET),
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
                rules = listOf(H("AGPL-3.0-or-later", HighlightTone.BLUE), H("自由软件", HighlightTone.TEAL), H("不附带任何明示或暗示的担保", HighlightTone.AMBER),
                    H("AGPL", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("YunX（云析）— 核心引擎与登录界面")
            HighlightedText(
                text = "Copyright (C) 2026 CYQawa · AGPL-3.0\nhttps://github.com/CYQawa/YunX\n\n解析、下载、网盘/视频账号仓库，以及各平台的登录页、账号 ViewModel 与多账号逻辑均直接来源于 YunX 源码。因 YunX 采用 AGPL-3.0，糯糯作为衍生作品同样以 AGPL-3.0 完整开源。",
                rules = listOf(H("YunX", HighlightTone.PRIMARY), H("AGPL-3.0", HighlightTone.BLUE), H("直接来源于 YunX 源码", HighlightTone.TEAL),
                    H("多账号", HighlightTone.PRIMARY),
                    H("AGPL", HighlightTone.PRIMARY),
                ),
            )
            SectionTitle("link-downloader")
            HighlightedText(
                text = "Copyright (C) MoyerZhang-Claude 及贡献者 · GPL-3.0\nhttps://github.com/MoyerZhang-Claude/link-downloader\n\n参考了其 yt-dlp 引擎版本选型、平台支持范围与登录产品设计。",
                rules = listOf(H("GPL-3.0", HighlightTone.BLUE), H("yt-dlp", HighlightTone.PRIMARY)),
            )
            SectionTitle("yt-dlp · Chaquopy · Python")
            HighlightedText(
                text = "yt-dlp：Unlicense（公共领域，可自由使用）\nyt-dlp-ejs：Unlicense AND MIT AND ISC\nChaquopy：MIT（Copyright (c) 2017-2025 Chaquo Ltd and contributors）\nPython 运行时：PSF License\n\nyt-dlp 负责上千个通用网站的视频解析；Chaquopy 让 Python 3.13 能在 Android 里跑起来。",
                rules = listOf(H("Unlicense", HighlightTone.TEAL), H("MIT", HighlightTone.BLUE), H("PSF License", HighlightTone.VIOLET), H("上千个通用网站的视频解析", HighlightTone.PRIMARY),
                    H("yt-dlp", HighlightTone.BLUE),
                ),
            )
            SectionTitle("Miuix 界面库与 Maple Mono 默认字体")
            HighlightedText(
                text = "Miuix：Apache License 2.0，Copyright 2025 compose-miuix-ui contributors。HyperOS 风格的设置项、卡片、开关与弹窗组件都基于它构建。\n\nMaple Mono CN：SIL Open Font License 1.1，Copyright 2022 The Maple Mono Project Authors（项目主页 https://github.com/subframe7536/maple-font）。字体允许随软件嵌入免费分发，但字体文件本身不可脱离软件单独售卖。为减小安装包体积，安装包内置的是保留 GB2312 常用汉字、常用符号与补充汉字的子集（未改动字形设计），遵循 OFL 许可证；你也可以在设置里导入自己的字体文件替换。",
                rules = listOf(H("Apache License 2.0", HighlightTone.BLUE), H("SIL Open Font License 1.1", HighlightTone.TEAL), H("不可单独售卖", HighlightTone.CORAL), H("字体子集", HighlightTone.AMBER),
                    H("Maple Mono CN", HighlightTone.TEAL),
                    H("GB2312", HighlightTone.BLUE),
                    H("Maple Mono", HighlightTone.VIOLET),
                ),
            )
            SectionTitle("其他第三方库")
            HighlightedText(
                text = "AndroidX / Jetpack Compose / Material3、AndroidX Media3（ExoPlayer）、OkHttp、Room、kotlinx.coroutines、kotlinx.serialization、Coil 3、multiplatform-markdown-renderer、ZXing Core、androidx.webkit 等均为 Apache-2.0 协议。\n\n另外补充一句协议兼容性：我们参考了 link-downloader 的功能设计思路（其许可为 GPL-3.0），GPL-3.0 与 AGPL-3.0 在协议层面互相兼容；而 YunX 的 AGPL-3.0 源码部分严格保留原版权头开源。\n\n完整许可证原文见项目仓库的 LICENSES 目录与 THIRD_PARTY_NOTICES.md。",
                rules = listOf(H("Apache-2.0", HighlightTone.BLUE), H("LICENSES", HighlightTone.PRIMARY),
                    H("Media3（ExoPlayer）", HighlightTone.TEAL),
                    H("ZXing Core", HighlightTone.BLUE),
                    H("YunX", HighlightTone.TEAL),
                    H("AGPL", HighlightTone.PRIMARY),
                ),
            )
            Spacer(Modifier.height(4.dp))
            DialogButtons(onDismiss = onDismiss)
        }
    }
}
