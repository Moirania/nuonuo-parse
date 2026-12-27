# NuoNuo（糯糯）

[![License](https://img.shields.io/badge/license-AGPL--3.0-orange.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Miuix-FFB800.svg)](https://github.com/compose-miuix-ui/miuix)
[![Release](https://img.shields.io/github/v/release/Moirania/nuonuo-parse)](https://github.com/Moirania/nuonuo-parse/releases/latest)

糯糯是一款开源免费的安卓链接解析下载工具。界面使用 [Miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 风格 Compose 组件库）构建，解析与下载内核基于 [YunX（云析）](https://github.com/CYQawa/YunX)，并内置 [yt-dlp](https://github.com/yt-dlp/yt-dlp) 通用引擎。把分享链接粘贴进来，剩下的交给糯糯。

## 功能

- 网盘分享解析：自动识别链接和提取码，浏览目录，获取直链并下载
- 视频与图文解析：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号等平台的作品解析与批量下载
- 通用视频解析：内置 yt-dlp 引擎，支持 YouTube、X（推特）、TikTok、Instagram 等上千个网站，可选清晰度、自动合并音轨
- GitHub 仓库解析：浏览仓库、目录、Release 与代码文件，支持镜像加速下载
- 账号登录（直接移植 YunX 原版源码）：网盘支持夸克、UC、迅雷、百度、139、123、115、光鸭、蓝奏云优享版、蓝奏云共 10 个平台；视频平台支持哔哩哔哩、抖音、小红书、快手、微博、AcFun、Pixiv、微信公众号。登录页、账号 ViewModel 与多账号管理逻辑直接来自 YunX 原项目源码，支持官方网页登录、扫码、手动粘贴 Cookie / Token、账号密码、短信验证码（迅雷另含应用内设备验证与网页登录兜底），登录态仅保存在本机
- 多账号管理：支持同一平台多个账号，设主账号、修改备注、退出单个账号、添加新账号（添加前自动清理 WebView 残留登录态，避免把旧账号重复保存）
- 解析页未登录直达登录：详情页「未登录」提示和报错页中涉及登录的提示都可以直接点击，跳转到对应平台的登录页
- 剪贴板识别：打开 App 时如果剪贴板里有链接，解析页顶部会弹出提示，一键粘贴并解析
- 下载目录：文件统一保存在 `/storage/emulated/0/Download/糯糯/`，在系统文件管理器的「下载」里就能找到
- 下载完成直接打开：不用再去翻系统文件夹。已完成任务点卡片或「打开文件」即可调起对应应用（图片可直接在软件内查看并缩放）；点「所在目录」可跳转系统文件管理器目录
- 二维码放大查看：赞赏码和 QQ 群二维码均可点击放大到全屏，支持双指缩放、双击放大和一键保存到相册（`Pictures/糯糯/`）
- 多色重点高亮：禁止倒卖声明、使用帮助、关于、开源许可与作者的话均采用 6 种语义颜色加淡底高亮，声明内容更完整详细
- 多线程分片下载：断点续传、任务暂停与继续、失败自动重试、限速、锁屏保持下载
- 后台下载：前台服务 + 通知栏进度，点击通知直接回到下载页
- 解析历史：最近解析记录保存在本地，点一下即可重新解析
- 系统分享接入：从其他 App 分享文本到糯糯，自动填入并开始解析
- 主题与外观：8 套预设配色、自定义主题色与调色风格、导入主题图片取色，支持浅色 / 深色 / 跟随系统
- 自定义字体：导入 ttf / otf 字体文件替换默认的 Sarasa Mono SC，立即全局生效
- 界面动效：页面切换、列表增删、展开收起、加载状态都有过渡动画
- Miuix 设置页：分组卡片、开关与箭头设置项、登录入口与状态展示
- 内置说明：使用帮助、想对用户说的话（原「作者的话」，含易性症与抑郁症科普与联系方式）、QQ 交流群、赞赏码、开源许可、关于与「开源免费 · 禁止倒卖」提示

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

### 通用引擎（yt-dlp）

YouTube、X（推特）、TikTok、Instagram 等上千个网站。解析结果会列出可选格式：

- 自带音轨的视频：直接下载
- 仅有画面的视频轨（mp4）：自动下载并合并最佳 m4a 音轨
- 仅音频：单独下载

通用引擎首次解析时会启动内置的 Python 运行时，需要稍等几秒；在国内访问 YouTube、X 等站点需要自备可用的网络环境。

## 已知限制

- Telegram、磁力链接与 BT 种子尚未合并进本版本。yt-dlp 只负责网页视频解析，磁力 / BT 需要额外的下载内核，后续会继续推进。
- yt-dlp 依赖内置的 Python 运行时，目前只打包了 `arm64-v8a` 架构，且仅支持 Android 7.0 及以上。
- 未登录时，网盘分享的文件列表仍可正常查看；夸克、UC 的部分文件可以游客直链下载，其余网盘在获取直链时会提示需要登录。小红书等需要登录态的视频平台同样会给出提示。
- 本版本未包含在线视频播放器与云盘文件管理（上传、转存）界面；下载的视频与音频点击后直接交由系统播放器打开。
- 仅支持 Android 7.0（API 24）及以上版本。

## 下载与安装

请前往 [Releases](https://github.com/Moirania/nuonuo-parse/releases/latest) 下载最新的 APK 安装包，在手机上允许安装未知来源应用后安装即可。

> 本软件为开源免费软件，禁止倒卖。如果你是通过付费购买、付费代装等任何形式拿到本软件的，说明你已经被骗了，请立刻联系卖家退款并向平台举报。

## 从源码构建

环境要求：

- JDK 21
- Android SDK：Platform 37.2（`compileSdk` 37，minor API level 2）、Build-Tools 37.0.0、Platform-Tools、NDK 28.2.13676358
- Python 3.13（供 Chaquopy 构建 yt-dlp 依赖使用；可通过环境变量 `CHAQUOPY_BUILD_PYTHON` 指定解释器路径，不指定则使用 PATH 中的 `python3`）
- 可用的网络环境用于下载 Gradle 依赖与 pip 包

构建步骤：

```bash
git clone https://github.com/Moirania/nuonuo-parse.git
cd nuonuo-parse
export CHAQUOPY_BUILD_PYTHON=/path/to/python3.13
./gradlew :app:assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

若 SDK 不在默认位置，请在项目根目录创建 `local.properties` 并写入 `sdk.dir=/path/to/android-sdk`。也可以直接设置环境变量 `ANDROID_HOME`。

Release 构建需要签名密钥，通过环境变量 `NUONUO_KEYSTORE`、`NUONUO_KEYSTORE_PASSWORD`、`NUONUO_KEY_ALIAS`、`NUONUO_KEY_PASSWORD` 传入；未配置时会回退为 debug 签名。

## 项目结构

```text
nuonuo-parse/
├── app/                    # 应用模块：Miuix 界面、主题、弹窗与资源
│   └── src/main/
│       ├── kotlin/io/github/moirania/nuonuoparse/
│       │   ├── ui/         # AppRoot、解析页、下载页、设置页、登录页、弹窗、主题
│       │   ├── util/       # 剪贴板链接识别、存储权限申请
│       │   ├── MainActivity.kt
│       │   ├── NuonuoApp.kt
│       │   └── AppPrefs.kt
│       ├── python/         # yt-dlp 桥接脚本（Chaquopy）
│       └── res/            # 字体、图标、二维码、启动图标
├── engine/                 # 引擎模块：基于 YunX（云析）的解析与下载内核，含直接移植的 YunX 原版登录页与账号 ViewModel
├── LICENSES/               # 第三方许可证全文
├── LICENSE                 # AGPL-3.0
└── THIRD_PARTY_NOTICES.md  # 第三方组件说明
```

## 技术栈

- Kotlin 2.5、Jetpack Compose、Android Gradle Plugin 9.5
- Miuix 0.9.5（`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`）
- Chaquopy 17.2.0 + Python 3.13 + yt-dlp 2026.12.12 + yt-dlp-ejs 0.9.0
- Room 2.8、OkHttp 4.12、Kotlinx Coroutines / Serialization
- Gopeed 内核桥接（来自 YunX）

## 致谢

- [YunX（云析）](https://github.com/CYQawa/YunX) — 解析与下载引擎，Copyright (C) 2026 CYQawa，AGPL-3.0
- [link-downloader](https://github.com/MoyerZhang-Claude/link-downloader) — 产品形态、平台清单与登录流程参考，Copyright (C) MoyerZhang-Claude 及贡献者，GPL-3.0
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) 与 [yt-dlp-ejs](https://github.com/yt-dlp/ejs) — 通用视频解析引擎，The Unlicense
- [Chaquopy](https://github.com/chaquo/chaquopy) — 在 Android 上运行 Python，MIT
- [Miuix](https://github.com/compose-miuix-ui/miuix) — HyperOS 风格 Compose 组件库，Apache-2.0
- [Sarasa Gothic（更纱黑体）](https://github.com/be5invis/Sarasa-Gothic) — 默认界面字体，SIL OFL 1.1

## 许可协议

本项目以 [GNU Affero 通用公共许可证 v3.0](LICENSE)（AGPL-3.0-or-later）发布。你可以自由使用、修改和分发，但必须保留相同的开源许可，并在分发时提供对应的完整源代码。第三方组件的许可与版权声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 `LICENSES/` 目录。

## 免责声明

- 本软件仅供个人学习、研究与备份自己拥有合法访问权限的内容使用。
- 请勿将本软件用于侵犯他人著作权、隐私权或其他合法权益，以及任何违反当地法律法规的用途。
- 本软件按「现状」提供，不附带任何明示或暗示的担保；使用本软件产生的一切后果由使用者自行承担。
- 本软件永久免费且开源。任何形式的倒卖、付费代装均与作者无关。
