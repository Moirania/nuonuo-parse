/*
 * 糯糯（NuoNuo）- 各平台下载线程支持说明
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.download

import com.yunx.app.data.prefs.SettingsRepository

/**
 * 各平台对「单个任务下载线程数」的真实支持情况。
 *
 * 设置页只有一个全局档位，但不同平台/下载方式有各自的硬限制，这里集中维护口径：
 * - [effectiveThreads] 是运行期真正采用的并发数（与 `DownloadManagerHolder` 的 threadProvider 一致）；
 * - [DETAIL] 是设置页「各平台线程支持说明」弹窗展示的完整文案。
 */
object DownloadThreadSupport {

    /** 该平台的下载是否受设置页线程档位控制（false = 固定值或由引擎自行调度） */
    fun usesThreadSetting(platform: String): Boolean = when (platform) {
        DownloadPlatform.XUNLEI,
        DownloadPlatform.CTFILE,
        DownloadPlatform.MAGNET -> false
        else -> true
    }

    /** 运行期实际采用的线程数：迅雷固定 8，城通最多 2，其余按用户设置（至少 1） */
    fun effectiveThreads(platform: String, configured: Int): Int = when (platform) {
        DownloadPlatform.XUNLEI -> SettingsRepository.XUNLEI_DOWNLOAD_THREADS
        DownloadPlatform.CTFILE -> configured.coerceIn(1, 2)
        else -> configured.coerceAtLeast(1)
    }

    /** 设置页列表里的一行摘要 */
    const val SUMMARY =
        "支持：网盘 / GitHub / CNB / Gitee / 视频与图文 / 通用网站；受限：迅雷固定 8、城通最多 2、HLS 与磁力/BT 不使用此线程档位"

    /** 设置页「各平台线程支持说明」弹窗正文 */
    val DETAIL: String = """
【支持多线程（按设置页 8 / 16 / 32 / 64 / 128 线程执行）】
· 网盘：夸克、UC、百度（CDN 模式）、139 云盘、123 云盘、115 网盘、光鸭云盘、蓝奏云优享版、蓝奏云
· 代码托管：GitHub、CNB、Gitee（含 Release 附件与目录内文件）
· 视频与图文：抖音、快手、小红书、微博、AcFun、哔哩哔哩（DASH 音轨合并前）、Pixiv、微信公众号
· 通用网站（yt-dlp 引擎）：YouTube、X、TikTok、Instagram 等
· 手动添加的直链、软件更新下载

【有限制 / 不使用此线程设置】
· 迅雷网盘：固定 8 线程（CDN 对单文件并发 Range 有阈值，超过会被降级为整文件 200 响应）
· 城通网盘：签名直链带 limit=2，实际最多 2 线程
· 磁力链接 / BT 种子：交给 Gopeed 引擎处理，不走内置分片线程设置
· 选择 Gopeed 下载引擎时的普通任务：由引擎自行调度连接数，不使用这里的线程档位
· 百度 P2P 模式：使用「百度 P2P 并发分片数」单独设置，不跟随此线程档位
· HLS（m3u8）流：按分片顺序单连接下载，不使用多线程
· 服务器不支持 Range 或返回大小未知：退化为单连接整文件下载

【说明】
· 线程数越高不一定越快：部分网盘会按账号或 IP 限速，过高并发反而更容易触发限流。
· 实际并发还受手机内存预算与系统限制约束；线程档位主要影响分片请求的并发度。
""".trimIndent()
}
