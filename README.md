# NuoNuo（糯糯）

[![License](https://img.shields.io/badge/license-AGPL--3.0-orange.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Miuix-FFB800.svg)](https://github.com/compose-miuix-ui/miuix)

糯糯是一款开源免费的安卓链接解析下载工具。界面使用 [Miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 风格 Compose 组件库）构建，解析与下载内核基于 [YunX（云析）](https://github.com/CYQawa/YunX)。把分享链接粘贴进来，剩下的交给糯糯。

## 功能

- 网盘分享解析：自动识别链接和提取码，浏览目录，获取直链并下载
- 视频与图文解析：抖音、快手、微博、AcFun、哔哩哔哩、Pixiv、微信公众号等平台的作品解析与批量下载
- GitHub 仓库解析：浏览仓库、目录、Release 与代码文件，支持镜像加速下载
- 多线程分片下载：断点续传、任务暂停与继续、失败自动重试、限速、锁屏保持下载
- 后台下载：前台服务 + 通知栏进度，点击通知直接回到下载页
- 解析历史：最近解析记录保存在本地，点一下即可重新解析
- 系统分享接入：从其他 App 分享文本到糯糯，自动填入并开始解析
- Miuix 设置页：分组卡片、开关与箭头设置项、单选弹窗，支持浅色 / 深色 / 跟随系统
- 内置说明：使用帮助、开源许可、关于、QQ 交流群、赞赏码与「开源免费，禁止倒卖」提示
- 全局使用 Sarasa Mono SC 字体

## 支持的平台

### 网盘与代码仓库

| 平台 | 说明 |
| --- | --- |
| 夸克网盘 | 支持免转存取链（可关闭），游客模式下部分文件可直接下载 |
| UC 网盘 | 支持直链解析，游客模式下部分文件可直接下载 |
| 迅雷云盘 | 支持链接与口令解析 |
| 百度网盘 | 支持 CDN 取流与 P2P 取流 |
| 139 云盘 | 支持链接与口令解析 |
| 123 云盘 | 支持链接解析 |
| 115 网盘 | 支持链接解析 |
| 光鸭云盘 | 支持链接解析 |
| 蓝奏云优享版 | 支持链接解析 |
| 蓝奏云 | 支持链接解析 |
| GitHub | 仓库、目录、Release、代码文件浏览与下载 |

### 视频与图文

抖音、小红书、快手、微博、AcFun、哔哩哔哩、Pixiv、微信公众号。

部分平台的解析需要登录态（例如小红书）。本版本暂未内置账号登录界面，详见「已知限制」。

## 已知限制

- 本版本基于 YunX（云析）引擎，暂未内置各网盘的账号登录界面。未登录时，网盘分享的文件列表仍可正常查看；夸克、UC 的部分文件可以游客直链下载，其余网盘在获取直链时会提示需要登录。视频解析中，小红书等需要登录态的平台同样会给出提示。
- [link-downloader](https://github.com/MoyerZhang-Claude/link-downloader) 的 yt-dlp 引擎（YouTube、X、TikTok、Instagram、Telegram、磁力链接等上千个站点）尚未合并进本版本。糯糯的产品形态与平台清单参考了该项目，后续会继续推进引擎整合。
- 本版本未包含在线预览播放器与云盘文件管理（上传、转存、多账号管理）界面。
- 仅支持 Android 7.0（API 24）及以上版本。

## 下载与安装

请前往 [Releases](https://github.com/Moirania/nuonuo-parse/releases/latest) 下载最新的 APK 安装包，在手机上允许安装未知来源应用后安装即可。

> 本软件为开源免费软件，禁止倒卖。如果你是通过付费购买、付费代装等任何形式拿到本软件的，说明你已经被骗了，请立刻联系卖家退款并向平台举报。

## 从源码构建

环境要求：

- JDK 21
- Android SDK：Platform 37.2（`compileSdk` 37，minor API level 2）、Build-Tools 37.0.0、Platform-Tools
- 可用的网络环境用于下载 Gradle 依赖

构建步骤：

```bash
git clone https://github.com/Moirania/nuonuo-parse.git
cd nuonuo-parse
./gradlew :app:assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

若 SDK 不在默认位置，请在项目根目录创建 `local.properties` 并写入 `sdk.dir=/path/to/android-sdk`。也可以直接设置环境变量 `ANDROID_HOME`。

## 项目结构

```text
nuonuo-parse/
├── app/                    # 应用模块：Miuix 界面、主题、弹窗与资源
│   └── src/main/
│       ├── kotlin/io/github/moirania/nuonuoparse/
│       │   ├── ui/         # AppRoot、解析页、下载页、设置页、弹窗、主题
│       │   ├── MainActivity.kt
│       │   ├── NuonuoApp.kt
│       │   └── AppPrefs.kt
│       └── res/            # 字体、图标、二维码、启动图标
├── engine/                 # 引擎模块：基于 YunX（云析）的解析与下载内核
├── LICENSES/               # 第三方许可证全文
├── LICENSE                 # AGPL-3.0
└── THIRD_PARTY_NOTICES.md  # 第三方组件说明
```

## 技术栈

- Kotlin 2.5、Jetpack Compose、Android Gradle Plugin 9.5
- Miuix 0.9.5（`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`）
- Room 2.8、OkHttp 4.12、Kotlinx Coroutines / Serialization
- Gopeed 内核桥接（来自 YunX）

## 致谢

- [YunX（云析）](https://github.com/CYQawa/YunX) — 解析与下载引擎，Copyright (C) 2026 CYQawa，AGPL-3.0
- [link-downloader](https://github.com/MoyerZhang-Claude/link-downloader) — 产品形态与平台清单参考，Copyright (C) MoyerZhang-Claude 及贡献者，GPL-3.0
- [Miuix](https://github.com/compose-miuix-ui/miuix) — HyperOS 风格 Compose 组件库，Apache-2.0
- [Sarasa Gothic（更纱黑体）](https://github.com/be5invis/Sarasa-Gothic) — 界面字体，SIL OFL 1.1

## 许可协议

本项目以 [GNU Affero 通用公共许可证 v3.0](LICENSE)（AGPL-3.0-or-later）发布。你可以自由使用、修改和分发，但必须保留相同的开源许可，并在分发时提供对应的完整源代码。第三方组件的许可与版权声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 `LICENSES/` 目录。

## 免责声明

- 本软件仅供个人学习、研究与备份自己拥有合法访问权限的内容使用。
- 请勿将本软件用于侵犯他人著作权、隐私权或其他合法权益，以及任何违反当地法律法规的用途。
- 本软件按「现状」提供，不附带任何明示或暗示的担保；使用本软件产生的一切后果由使用者自行承担。
- 本软件永久免费且开源。任何形式的倒卖、付费代装均与作者无关。
