# 第三方组件与许可说明

糯糯（NuoNuo）以 GNU Affero 通用公共许可证 v3.0（AGPL-3.0-or-later）发布。本项目包含或基于以下第三方作品，完整许可文本见 `LICENSES/` 目录。

## YunX（云析）

- 项目：https://github.com/CYQawa/YunX
- 版权：Copyright (C) 2026 CYQawa
- 许可：GNU Affero General Public License v3.0（见 `LICENSES/AGPL-3.0.txt`）
- 使用方式：`engine/` 模块中的解析与下载内核（网盘解析、视频解析、分片下载、Gopeed 内核桥接、数据库与网络层）来自 YunX，并按 AGPL-3.0 第 5 条进行了修改（调整资源与字符串加载方式、解耦宿主 Activity、替换界面层、统一下载目录为 `Download/糯糯`）。
- 自 v1.1.0 起，YunX 原项目的登录界面源码（`ui/login/`）、各账号 ViewModel（`ui/viewmodel/*AccountViewModel.kt`）、账号管理弹窗与列表（`ui/screens/`）、`PlatformLogos` 与 `ExpressiveLoading` 组件被复制到 `engine/src/main/kotlin/com/yunx/app/` 对应包下使用。
- 自 v1.1.1 起，为提供与 YunX 完全一致的网盘文件夹浏览、多选、转存与在线预览体验，进一步从 YunX 原项目复制了以下源码到 `engine/` 模块：
  - `ui/resolve/`：`ShareDetailScreen.kt`、`ResolveFileActionSheet.kt`、`DownloadLinkDialog.kt`
  - `ui/preview/`：`MediaPreviewScreen.kt`、`PreviewTextLoader.kt`、`CloudPreview.kt`（`PreviewLauncher.kt` 此前已在 engine）
  - `ui/screens/`：8 个网盘平台的转存弹窗（`BaiduSaveSheet`、`C139SaveSheet`、`GuangYaSaveSheet`、`Pan115SaveSheet`、`Pan123SaveSheet`、`SaveToCloudSheet`、`UCSaveSheet`、`XunleiSaveSheet`）
  - `ui/viewmodel/`：对应的 8 个网盘 `*CloudViewModel.kt` 与 `PendingDownload.kt`
  - `ui/components/`：`FileNameText.kt`、`OperationSheet.kt`、`ScrollToTopButton.kt`、`GitHubMarkdownImageTransformer.kt`（含 `RemoteImageLoader.kt`）、`MarkdownTypography.kt`
  - `ui/items/MultiSelectBar.kt`、`ui/theme/ThemeController.kt`
  - 辅助适配文件 `ResolveSheetComponents.kt`、`SaveStepComponents.kt`、`ThemeHelpers.kt` 按 YunX 原实现补齐编译所需组件，并与原文件一样置于 `com.yunx.app` 包下、随本项目整体以 AGPL-3.0 开源。
- 本地修改说明：在 `DownloadLinkDialog.kt` 中额外加入了「分享直链」按钮（调用系统分享文本），并在 app 模块的 `YunxShareDetailHost.kt` 中把 README 区域接入 YunX 的 `compactMarkdownTypography` 与 `GitHubMarkdownImageTransformer`。所有修改后的完整源代码均公开于本仓库。

## link-downloader（链接解析下载器）

- 项目：https://github.com/MoyerZhang-Claude/link-downloader
- 版权：Copyright (C) MoyerZhang-Claude 及贡献者
- 许可：GNU General Public License v3.0（见 `LICENSES/GPL-3.0.txt`）
- 使用方式：本项目的产品形态、平台支持清单、账号登录流程参考了该项目。v1.1.1 借鉴了其特色功能设计思路（链接转直链与二维码分享、批量解析、网页源码/运行时资源嗅探、Cookie 导入、清晰度偏好、字幕提取、解析内核在线更新），相关 Kotlin 实现（`util/DirectLinkHelper.kt`、`WebSniffer.kt`、`CookieStore.kt`、`KernelUpdater.kt`、`SubtitleFormatter.kt` 与 `ui/tools/ToolsDialogs.kt`）为本项目自行编写并适配 YunX/Miuix 架构。GPL-3.0 与 AGPL-3.0 条款互相兼容，修改后的完整源代码均在本仓库公开。通用解析引擎通过 PyPI 官方包引入 yt-dlp 与 yt-dlp-ejs，并支持运行时从 PyPI 拉取新版 wheel。

## yt-dlp

- 项目：https://github.com/yt-dlp/yt-dlp
- 版权：yt-dlp contributors
- 许可：The Unlicense（见 `LICENSES/Unlicense.txt`）
- 使用方式：通过 Chaquopy 的 pip 依赖 `yt-dlp==2026.12.12` 打包进 APK，作为 YouTube、X、TikTok、Instagram 等上千个站点的通用解析引擎，由 `app/src/main/python/nuonuo_ytdlp.py` 调用；用户触发「解析内核在线更新」时，会从 PyPI 官方 JSON API 下载新版 wheel（核对 PyPI 提供的 SHA-256）解压到应用私有目录运行。

## yt-dlp-ejs

- 项目：https://github.com/yt-dlp/ejs
- 版权：Simon Sawicki 及贡献者
- 许可：The Unlicense（主许可，见 `LICENSES/Unlicense.txt`）；其内置的 JavaScript 依赖分别以 MIT（astring）与 ISC（meriyah）许可发布
- 使用方式：通过 Chaquopy 的 pip 依赖 `yt-dlp-ejs==0.9.0` 打包进 APK，为 yt-dlp 提供 YouTube 等站点所需的 JavaScript 挑战求解支持。

## Chaquopy

- 项目：https://github.com/chaquo/chaquopy
- 版权：Copyright (c) 2017-2025 Chaquo Ltd and contributors
- 许可：MIT License（见 `LICENSES/Chaquopy-MIT.txt`）
- 使用方式：Gradle 插件 `com.chaquo.python` 17.2.0 与运行时库，用于在 Android 应用内运行 Python 3.13 及 pip 依赖。

## Python

- 项目：https://www.python.org/
- 版权：Copyright (c) Python Software Foundation
- 许可：Python Software Foundation License Version 2（见 `LICENSES/PSF-2.0.txt`）
- 使用方式：Chaquopy 在 APK 中内置 Python 3.13 运行时。

## Miuix

- 项目：https://github.com/compose-miuix-ui/miuix
- 版权：Copyright 2025, compose-miuix-ui contributors
- 许可：Apache License 2.0（见 `LICENSES/Apache-2.0.txt`）
- 使用方式：界面组件库，通过 Maven 依赖引入 `miuix-ui`、`miuix-preference`、`miuix-icons-symbol`。

## Maple Mono（Maple Mono CN 默认字体）

- 项目：https://github.com/subframe7536/maple-font
- 版权：Copyright 2022 The Maple Mono Project Authors
- 许可：SIL Open Font License 1.1（见 `LICENSES/OFL-1.1.txt`）
- 使用方式：`app/src/main/res/font/maple_mono_cn.ttf` 为 Maple Mono CN Regular 的字体子集（保留 GB2312 汉字、常用符号与补充常用字，共约 8323 字符，未改动字形设计），作为 v1.1.1 起的默认界面字体，替代了早期版本的 Sarasa Mono SC。遵循 OFL 1.1，字体可随软件免费嵌入分发，不可脱离软件单独售卖；如随修改版再分发并保留字体名称，请遵守 OFL 的保留字体名称条款。

## 其他 Apache-2.0 第三方库

以下组件通过 Maven 依赖引入，均以 Apache License 2.0 发布（许可证全文见 `LICENSES/Apache-2.0.txt`）：

- AndroidX Core、Activity、Lifecycle、Room、WebKit、Material3、Jetpack Compose（Runtime、UI、Foundation、Animation）
- **AndroidX Media3（ExoPlayer、UI、HLS）1.4.1**：用于 YunX 原版在线视频/音频预览播放器
- **Coil 3（coil-compose、coil-network-okhttp）3.0.4**：用于预览页与 GitHub Markdown 图片加载
- **multiplatform-markdown-renderer-m3 0.35.0**（Mike Penz）：用于 GitHub / CNB / Gitee README、Markdown 文本预览与软件更新弹窗的更新内容渲染
- **ZXing Core 3.5.3**：用于生成直链分享二维码与识别相册二维码图片
- OkHttp 4.12（Square）、Kotlinx Coroutines、Kotlinx Serialization

## 图标与图片

- 各平台图标位于 `engine/src/main/res/drawable/` 与 `drawable-nodpi/`，其中平台图标主要来自 YunX 项目（AGPL-3.0），仅用于标识对应平台。
- 微信图标 `logo_wechat_mp.png` 由项目作者提供，用于标识微信/公众号平台。
- CNB 图标 `logo_cnb.xml` 依据 CNB 官方站点 `https://cnb.cool/images/favicon.svg` 转为 Android VectorDrawable，仅用于标识 CNB 平台。
- YouTube、X、TikTok、Instagram 品牌图标（`logo_youtube.xml`、`logo_x.xml`、`logo_tiktok.xml`、`logo_instagram.xml`）依据各平台公开官方品牌造型绘制（参考 Simple Icons 图形路径，https://simpleicons.org/ ，CC0 1.0；配色采用各品牌官方配色），仅用于标识对应解析来源平台。YouTube、X、TikTok、Instagram 名称与商标归其各自权利人所有，本项目与上述公司无隶属或背书关系。
- Gitee 图标 `logo_gitee.xml` 参考 Simple Icons 的 Gitee 图形路径绘制（https://simpleicons.org/ ，图标路径 CC0 1.0；品牌红 `#C71D23`），仅用于标识 Gitee 平台。Gitee 名称与商标归其各自权利人所有，本项目与 Gitee 无隶属或背书关系。
- 城通网盘图标 `logo_ctfile.png` 来自城通官网公开静态资源 `https://urlstatic.ctfile.com/assets/logo-Duae6WBF.png`，仅用于标识城通网盘平台；城通网盘名称与商标归其权利人所有，本项目与城通无隶属或背书关系。
- 应用图标与 QQ 群二维码、赞赏码由项目作者提供。
