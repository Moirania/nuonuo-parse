# 第三方组件与许可说明

糯糯（NuoNuo）以 GNU Affero 通用公共许可证 v3.0（AGPL-3.0-or-later）发布。本项目包含或基于以下第三方作品，完整许可文本见 `LICENSES/` 目录。

## YunX（云析）

- 项目：https://github.com/CYQawa/YunX
- 版权：Copyright (C) 2026 CYQawa
- 许可：GNU Affero General Public License v3.0（见 `LICENSES/AGPL-3.0.txt`）
- 使用方式：`engine/` 模块中的解析与下载内核（网盘解析、视频解析、分片下载、Gopeed 内核桥接、数据库与网络层）来自 YunX，并按 AGPL-3.0 第 5 条进行了修改（调整资源与字符串加载方式、解耦宿主 Activity、替换界面层）。修改后的完整源代码即本仓库。

## link-downloader（链接解析下载器）

- 项目：https://github.com/MoyerZhang-Claude/link-downloader
- 版权：Copyright (C) MoyerZhang-Claude 及贡献者
- 许可：GNU General Public License v3.0（见 `LICENSES/GPL-3.0.txt`）
- 使用方式：本项目的产品形态、平台支持清单、使用文档与界面文案参考了该项目；本版本未直接包含其源代码或二进制文件。

## Miuix

- 项目：https://github.com/compose-miuix-ui/miuix
- 版权：Copyright 2025, compose-miuix-ui contributors
- 许可：Apache License 2.0（见 `LICENSES/Apache-2.0.txt`）
- 使用方式：界面组件库，通过 Maven 依赖引入 `miuix-ui`、`miuix-preference`、`miuix-icons-symbol`。

## Sarasa Gothic（更纱黑体）

- 项目：https://github.com/be5invis/Sarasa-Gothic
- 版权：Copyright (C) 2015-2026 Renzhi Li (aka. Belleve Invis)
- 许可：SIL Open Font License 1.1（见 `LICENSES/OFL-1.1.txt`）
- 使用方式：`app/src/main/res/font/sarasa_mono_sc.ttf` 为 Sarasa Mono SC Regular 字体文件。

## AndroidX 与其他库

以下组件通过 Maven 依赖引入，均以 Apache License 2.0 发布：

- AndroidX Core、Activity、Lifecycle
- Jetpack Compose（Runtime、UI、Foundation）
- Room
- WebKit
- OkHttp（Square）
- Kotlinx Coroutines、Kotlinx Serialization

## 图标与图片

- 各平台图标位于 `engine/src/main/res/drawable/logo_*.png`，来自 YunX 项目，仅用于标识对应平台。
- 应用图标与 QQ 群二维码、赞赏码由项目作者提供。
