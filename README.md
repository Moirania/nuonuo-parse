# NuoNuo（糯糯）

[![License](https://img.shields.io/badge/license-AGPL--3.0-orange.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Miuix-FFB800.svg)](https://github.com/compose-miuix-ui/miuix)
[![Release](https://img.shields.io/github/v/release/Moirania/nuonuo-parse)](https://github.com/Moirania/nuonuo-parse/releases/latest)

糯糯是一款开源免费的安卓链接解析下载工具。界面使用 [Miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 风格 Compose 组件库）构建，解析与下载内核基于 [YunX（云析）](https://github.com/CYQawa/YunX)，并内置 [yt-dlp](https://github.com/yt-dlp/yt-dlp) 通用引擎。把分享链接粘贴进来，剩下的交给糯糯。

- 当前版本：**v1.261231.22**（`versionCode 5`）
- 作者：**刘雨欣**（GitHub: [Moirania](https://github.com/Moirania)）
- 仓库地址：https://github.com/Moirania/nuonuo-parse

## 1.261231.22 更新一览

- **新增图文合成轮播视频（抖音 / 快手 / TikTok）**：图文作品结果页新增「图文合成轮播视频」卡片，按图片顺序每张停留 2.5 秒，用手机本地 MediaCodec 编码 H.264 视频轨与 AAC 音轨并合轨成标准 MP4，保存到 `Download/糯糯/`，不依赖 ffmpeg 或第三方服务器。默认混入作品原声作为背景音乐（抖音取 `music.play_url`，快手取 `soundTrack` / `music` / 图集内嵌音频，TikTok 图片帖取 `music.playUrl`），原声短于视频时长时自动循环、长于视频时自动截断；原声下载或转码失败会自动回退为无声视频并提示原因。结果页可随时勾选 / 取消「带背景音乐（作品原声）」，设置页也提供默认开关。
- **设置页新增「各平台线程支持说明」**：点开可查看完整清单 —— 支持多线程（按 8 / 16 / 32 / 64 / 128 线程执行）的网盘、GitHub / CNB / Gitee、视频与图文、yt-dlp 通用网站、手动直链与软件更新；以及迅雷固定 8 线程、城通最多 2 线程、磁力 / BT 与 Gopeed 引擎任务不跟随线程档位、百度 P2P 使用独立并发设置、HLS 与不支持 Range 的地址退化为单连接等限制。
- **版本号更新为 1.261231.22**（`versionCode 5`），签名证书不变，可直接覆盖安装。

## 1.1.2 更新一览

- **新增 Gitee（gitee.com）公开仓库解析**：支持仓库目录逐层浏览、`tree` 链接直达子目录、单文件 raw 直链、Releases 列表（最新 / 预发布徽章与分页）与上传附件下载、README Markdown 渲染与下拉刷新；支持粘贴仓库内 `blob` / `raw` / Release 附件链接直接取链。未配置令牌时走 Gitee 网页自身使用的公开目录 JSON 与页面接口，绕开 `api/v5` 匿名 403 IP 限流；配置 Gitee 私人令牌后优先走官方 `api/v5`。因 Gitee 官方源码 zip 下载页带图形验证码，列表不提供源码 zip 虚拟项。
- **新增城通网盘（ctfile.com）分享解析**：支持 `f` / `file` / `d` / `dir` / `l` / `list` / `s` / `share` 分享链接与自定义分享域名；提取码可放在 `?p=`、`?passcode=` 或随文案的「访问密码：xxxx」中。遇到官方 423 安全校验时自动在本地并行求解官方 ALTCHA（PBKDF2/SHA-256）工作量证明（不经过任何第三方解析服务器），缓存短时 `access_pass`；支持文件夹逐层浏览（自动拉满分页）、多选与整文件夹递归批量下载，取链接口返回倒计时或凭证过期时自动处理重试。下载带官方要求的浏览器 UA 并上报一次开始审计事件；城通签名直链 `limit=2` 限制并发连接数，下载线程自动收敛到 2 以内。
- **设置页新增 GitHub / CNB / Gitee / 城通令牌登录**：新增「代码托管与扩展平台登录」区与专属令牌登录页，提供官方令牌创建页跳转、剪贴板粘贴、密码框掩码与显示切换、联网验证身份（验证通过才保存）、掩码回显与一键清除令牌。GitHub 令牌直接复用下载器与备份共用的 `GitHubTokenStore`；CNB 请求携带 `Authorization: Bearer`。
- **修复「单个任务下载线程数」选了 64 / 128 线程仍按 32 线程下载**：设置页只有一个全局线程档位，但此前各平台（网盘、GitHub / CNB / Gitee、视频与通用链接）读取的是从未写入过的平台独立键，导致全部回落到默认 32；现在除迅雷固定 8、城通按 CDN 限制收敛到 2 外，所有平台统一按设置页选择的 8 / 16 / 32 / 64 / 128 线程执行。
- **软件更新弹窗「更新内容」恢复 Markdown 渲染**：通过 `MiuixMaterialThemeBridge` 跟随当前主题色，与 README 共用紧凑 Markdown 排版（标题、加粗、列表、代码块与链接正常渲染）。
- **矢量图标按钮规范化，去掉成片黄色文字胶囊**：下载页右上角改回统一 40dp、严格居中的矢量图标按钮（全部暂停、全部继续、清空列表，清空用红色图标区分，点按有确认框或 Toast 提示，均带中文读屏标签）；任务卡片尾部改为暂停 / 继续 / 重新下载与删除图标；直链分享列表每行操作改为右对齐的「复制 / 分享 / 二维码 / 下载」四个 36dp 浅底图标按钮；批量解析展开的直链与首页「特色工具」右上角入口（Cookie 导入、解析内核更新、检查应用更新）同样改为统一居中的矢量图标按钮。其余次要文字按钮改为 Miuix 默认中性灰底样式，不再整片使用实心主色黄胶囊；「全部下载」也改为顶栏下载图标按钮。
- **YouTube、X、TikTok、Instagram 使用真实品牌图标**：首页「支持的平台 → 更多网站（yt-dlp 通用引擎）」不再用纯文字标签，改为 YouTube 红白播放键、X 官方标志、TikTok 黑底三色音符、Instagram 渐变相机四个品牌矢量图标；通用解析结果卡片顶部也会显示对应站点图标。深色模式下 GitHub 与 X 的黑色剪影图标自动反白（保留透明通道）。
- **接入 CNB（cnb.cool）**：支持平台列表中 GitHub 第一、CNB 第二、夸克最后，使用 CNB 官方橙色标志。支持公开仓库代码目录浏览、文件与源码 zip 直链、Releases 列表（含 Latest / Pre-release / Draft 徽章）与附件下载、README 渲染、组织/空间公开仓库列表与分页、raw / blob / Release 附件链接直接取链、多选递归批量下载（可取消）以及历史记录与剪贴板平台识别。公开数据走 `https://cnb.cool/<repo>/-/git/...` 与 `/-/releases` 匿名接口（带 `Accept: application/json`），免登录、下载不套 GitHub 镜像加速前缀；不支持私有仓库与需登录接口。
- **文案去重与文件名清理**：抖音等视频卡片的正文与标题完全相同时只显示一次；下载与展示文件名自动清理 `#话题标签`、全角 `＃` 和小红书 `[话题]` 格式，先拆出扩展名（如 `.mp4`）再清洗正文，避免扩展名被标签一起吃删，并保护 `C#` 等写法。
- **未支持链接提前提示与分享提醒**：粘贴磁力链接（`magnet:`）、迅雷 / 电驴协议或 Telegram（`t.me` / `tg://`）链接时，直接给出未集成的中文原因提示（也加入批量解析与直链工具判断），不再交给 yt-dlp 报底层错误。点「分享直链」图标调起系统分享面板后会弹出 Toast 提醒「直链有时效与防盗链限制，分享后请提醒对方尽快下载」。使用帮助与关于页新增「支持 / 未集成进手机包的功能边界」说明。

## 1.1.1 更新一览（部分按钮形态已被 1.1.2 取代）

- **支持平台图标调整**：GitHub 移到原夸克的位置（第一个），夸克移到原 GitHub 的位置（最后一个）；微信图标换成经典绿底白双气泡圆角图标。
- **默认字体更换为 Maple Mono CN**：默认使用 Maple Mono CN Regular 的常用字子集（GB2312 汉字 + 常用符号 + 补充常用字），等宽清晰、体积更小；仍可在设置中导入自己的 ttf / otf 字体。
- **主题预设扩充为 10 套**：新增「落日珊瑚」「摩卡可可」，主题配色弹窗采用整齐的 5 列 × 2 行排布。
- **与 YunX 一致的原版网盘文件夹预览和下载体验**：直接移植 YunX 原版分享详情页（`ShareDetailScreen`）、多选工具栏、文件操作面板、各网盘转存弹窗、在线预览页（`MediaPreviewScreen`，支持图片、视频、音频、文本与 Markdown）和取链弹窗（`DownloadLinkDialog`）。GitHub 详情页支持目录浏览、README 渲染、`forked from` 标识与刷新。
- **视频文案一键复制，自动忽略 `#视频标签`**：解析出的视频结果页提供「复制文案（自动去#标签）」按钮，自动清理抖音/快手/B站话题标签、全角 `＃` 标签、小红书 `#话题[话题]#` 格式，保留正文换行并保护 `C#` 等写法，复制后提示去掉了几个标签。同时保留「复制标题」「分享文案」「分享直链」。
- **链接解析成直链并分享给别人**：支持单链接与批量链接（一次最多 30 条）解析直链，默认只显示「含声音」格式（可切换全部），每条直链可一键复制、系统分享、生成高清二维码（支持点击放大、保存到相册）或直接下载。提示直链时效与防盗链注意事项。
- **网页资源嗅探**：对未专门适配的网页抓取 HTML/JS 源码并配合轻量 WebView 网络拦截找出 `.mp4` / `.m3u8` 等媒体地址，支持复制、分享与下载。
- **二维码识别**：从相册选择二维码图片即可解码，自动把里面的链接填入解析框（支持深色反色二维码）。
- **Cookie 导入与 yt-dlp 内核在线更新**：支持导入浏览器导出的 `cookies.txt` 文件、粘贴 Netscape 文本或 Cookie 请求头，改善需要登录态的网站解析成功率；可一键从 PyPI 检查并下载最新 yt-dlp wheel 包，核对官方 SHA-256 后在应用内解压并热切换 Python 内核，失败自动回退内置版本，也可手动恢复内置内核。清晰度偏好（1080P / 720P 等）与「优先 H.264 编码」可在设置中调整；字幕自动转 SRT 保存到 `Download/糯糯/字幕/`，封面可直接下载。
- **软件更新自动检测**：启动后自动检查 GitHub 最新 Release（可在设置中关闭），首页显示新版本横幅；支持下载进度显示、直连失败切换镜像加速、核对 APK SHA-256（GitHub asset digest 或 Release 说明中的校验值）与签名证书一致性，全部通过后才调起系统安装器；支持跳过某个版本。
- **解析页与下载页细节改进**：视频/格式行首与行尾不再重复出现两个下载图标（行首改为播放/音频标识，行尾保留唯一下载入口）；下载页右上角原来的 `||`、`▶` 图标按钮已改为文字按钮「全部暂停」「全部继续」「清空」，一眼看懂用途；「最近解析」支持关键词搜索和「全部 / 网盘 / 视频 / 其他」筛选。
- **全面屏手势与返回体验适配**：开启 Android 13+ 预测性返回回调。从屏幕边缘滑动返回时按优先级处理：先关闭弹窗/全屏预览、退出多选、退回网盘上一级目录，在「下载」「设置」页先切回解析首页；只有在解析首页空闲时才提示「再按一次退出糯糯」，2 秒内再次返回才退出，后台下载任务不中断。
- **弹窗文案与多色高亮全面扩充**：禁止倒卖声明、使用帮助、想对用户说的话、关于糯糯、QQ 群、请作者喝杯奶茶、开源许可均补充了大量新内容，高亮规则扩充至数百条，并在软件内完整说明 YunX 原版预览与特色工具箱的用法。

## 功能总览

- 网盘分享解析：自动识别链接和提取码，浏览文件夹目录、多选文件、转存到自己的网盘、获取直链下载，以及图片 / 视频 / 音频 / 文本在线预览
- 视频与图文解析：抖音、快手、小红书、微博、AcFun、哔哩哔哩、Pixiv、微信公众号等平台的作品解析、文案去标签复制与批量下载
- 通用视频解析：内置 yt-dlp 引擎，支持 YouTube、X（推特）、TikTok、Instagram 等上千个网站（支持平台列表展示四者官方品牌矢量图标），可选清晰度、自动合并音轨、字幕转 SRT 与封面下载
- 代码仓库解析：GitHub 仓库浏览、目录、Release、README 预览与镜像加速下载；CNB（cnb.cool）与 Gitee（gitee.com）公开仓库目录 / Release / 附件 / README 浏览与直链下载（公开仓库免登录可用，不套 GitHub 镜像；CNB 另支持源码 zip）
- 城通网盘分享解析：支持 `f/d/l/s` 等分享链接与提取码、目录逐层浏览、本地自动完成官方 PBKDF2 安全校验、文件与文件夹递归直链下载
- 代码托管与扩展平台令牌登录：GitHub（Personal Access Token，提升接口限额）、CNB（访问令牌）、Gitee（私人令牌）、城通网盘（session_token），支持在线验证与一键清除
- 账号登录（直接移植 YunX 原版源码）：网盘支持夸克、UC、迅雷、百度、139、123、115、光鸭、蓝奏云优享版、蓝奏云共 10 个平台；视频平台支持哔哩哔哩、抖音、小红书、快手、微博、AcFun、Pixiv、微信公众号。支持官方网页登录、扫码、手动粘贴 Cookie / Token、账号密码、短信验证码（迅雷另含应用内设备验证与网页登录兜底），登录态仅保存在本机
- 多账号管理：支持同一平台多个账号，设主账号、修改备注、退出单个账号、添加新账号（添加前自动清理 WebView 残留登录态）
- 剪贴板识别与系统分享：打开 App 时若剪贴板有链接会弹出提示一键解析；从其他 App 分享文本到糯糯会自动填入并解析
- 下载目录与直接打开：文件统一保存在 `/storage/emulated/0/Download/糯糯/`，已完成任务可直接在软件内看图或调起系统应用打开，也可跳转所在目录
- 下载引擎：多线程分片下载、断点续传、任务暂停与继续、失败自动重试、限速、前台服务与通知栏进度
- 解析历史：本地保存最近解析记录，支持搜索与分类筛选
- 主题与外观：10 套预设配色、自定义主题色与调色风格、导入主题图片取色，支持浅色 / 深色 / 跟随系统；默认字体 Maple Mono CN，支持导入自定义字体
- 二维码查看与分享：赞赏码、QQ 群二维码与直链分享二维码均可放大、双指缩放、保存到相册

## 支持的平台

### 网盘与代码仓库

| 平台 | 说明 |
| --- | --- |
| GitHub | 仓库、目录、Release、代码文件浏览与 README 渲染、镜像加速下载（位于支持平台列表第一位） |
| CNB（cnb.cool） | 公开仓库代码目录、文件直链、源码 zip、Releases 与附件、README、组织公开仓库列表；免登录、不走 GitHub 镜像（位于支持平台列表第二位） |
| Gitee | 公开仓库目录逐层浏览、单文件 raw、Release 附件与 README 渲染；匿名走网页公开接口绕开 api/v5 限流，可配私人令牌走 v5；源码 zip 因图形验证码不提供 |
| 城通网盘（ctfile.com） | `f/d/l/s` 等分享链接、提取码、目录浏览与文件/文件夹下载直链；自动本地计算 PBKDF2 安全校验；免费下载限速由城通官方策略决定 |
| UC 网盘 | 支持直链解析、原版文件夹详情页，游客模式下部分文件可直接下载 |
| 迅雷云盘 | 支持链接与口令解析 |
| 百度网盘 | 支持 CDN 取流与 P2P 取流 |
| 139 云盘 | 支持链接与口令解析 |
| 123 云盘 | 支持链接解析 |
| 115 网盘 | 支持链接解析 |
| 光鸭云盘 | 支持链接解析 |
| 蓝奏云优享版 | 支持链接解析 |
| 蓝奏云 | 支持链接解析 |
| 夸克网盘 | 支持免转存取链（可关闭）、原版文件夹详情页，游客模式下部分文件可直接下载（位于支持平台列表最后一位） |

### 视频与图文

抖音、小红书、快手、微博、AcFun、哔哩哔哩、Pixiv、微信公众号，以及 YouTube、X、TikTok、Instagram（首页展示官方品牌矢量图标）和 yt-dlp 支持的上千个通用网站。

## 已知限制（请在使用前了解）

- **Telegram、磁力链接与 BT 种子下载仍不支持**。yt-dlp 只负责网页视频解析，BT/磁力需要额外的下载内核；粘贴 magnet / BT / Telegram 链接时软件会直接提示不支持。
- **link-downloader 的部分桌面级功能未集成进手机包**：弹幕烧录进视频、本地 BT 下载引擎、直播录制、Telegram MTProto 客户端、Google Drive 网盘备份、AI 助手等功能并未移植进糯糯；本次集成的是手机端适用的直链分享、二维码生成/识别、批量解析、网页嗅探、Cookie 导入、清晰度偏好、字幕/封面下载和内核在线更新等能力。
- **网页嗅探不解 DRM**：网页资源嗅探只能提取网页公开请求的普通媒体地址，无法破解 Widevine 等 DRM 加密流。
- **直链有时效与防盗链**：解析出的直链通常绑定临时签名、IP 或 User-Agent，放久会过期；分享给别人时建议提醒对方尽快下载，部分链接还需带特定请求头才能下载。
- **CNB 默认匿名读取公开仓库**：CNB 目录接口使用网页公开接口读取，私有仓库、组织内权限受限仓库需权限；可在设置页保存 CNB 令牌供请求携带 Bearer 头。下载直链带临时参数或防盗链时同样遵循各平台规则。
- **Gitee 限制**：匿名 `api/v5` 在共享网络出口常返回 403 限流，因此未配令牌时目录与 README 走网页公开接口；用户个人主页仓库列表仍调 `api/v5`，若触发限流可在设置页配置 Gitee 私人令牌或直接粘贴仓库链接。Gitee 源码 zip 打包下载页要求图形验证码，未提供一键源码 zip 下载；不登录时目录 JSON 不含精确文件大小。
- **城通网盘限制**：部分分享强制要求城通登录态（可在设置页填入网页登录后的 `session_token`）；免费通道下载速度由城通官方策略限制（实测普通分享官方限速约 30KB/s）；CDN 签名直链有有效期且 `limit=2` 限制同时连接数（糯糯已自动限制线程数 ≤2）。应用内设置页新增令牌登录入口，更新弹窗更新内容已改为 Markdown 渲染。
- **图文合成视频限制**：轮播合成完全在手机本地用 MediaCodec 完成（不依赖 ffmpeg），速度取决于手机 CPU 与硬件编码器；图片统一按第一张比例铺满画布并居中裁切，每张停留 2.5 秒。抖音 / 快手原声取自作品详情字段，TikTok 图片帖需要 yt-dlp 能正常访问 TikTok（境外站点需自备网络，必要时在「网站 Cookie 管理」导入 Cookie）；取不到原声或音轨转码失败时会自动生成无声视频并在结果里提示原因。
- **架构与网络要求**：yt-dlp 依赖内置 Python 运行时，目前只打包 `arm64-v8a` 架构，支持 Android 7.0（API 24）及以上。访问 YouTube、X、TikTok 等境外站点需要自备可用网络环境。
- **字体子集限制**：内置 Maple Mono CN 为减小安装包体积做了子集化，遇到极个别生僻字时可在设置里导入完整字体文件替换。
- **未做真机实测**：本版本通过了自动化编译、单元测试与界面测试、APK 解包与签名校验，但构建环境没有真机和模拟器 KVM 加速，YunX 原版在线预览播放、WebView 嗅探、yt-dlp 内核在线热切换和系统安装器调起等实机流程请以真机表现为准，遇到问题欢迎到 QQ 群反馈。

## 下载与安装

请前往 [Releases](https://github.com/Moirania/nuonuo-parse/releases/latest) 下载最新的 APK 安装包，在手机上允许安装未知来源应用后安装即可。1.1.0、1.1.1、1.1.2 与 1.261231.22 使用同一签名证书，可直接覆盖安装；更早的 1.0.0 版本已从 Releases 下架。

> 本软件为开源免费软件，禁止倒卖。如果你是通过付费购买、付费代装等任何形式拿到本软件的，说明你已经被骗了，请立刻联系卖家退款并向平台举报。

## 从源码构建

环境要求：

- JDK 21
- Android SDK：Platform 37.2（`compileSdk` 37，minor API level 2）、Build-Tools 37.0.0、Platform-Tools、NDK 28.2.13676358
- Python 3.13（供 Chaquopy 构建 yt-dlp 依赖使用；可通过环境变量 `CHAQUOPY_BUILD_PYTHON` 指定解释器路径）
- 可用的网络环境用于下载 Gradle 依赖与 pip 包

构建步骤：

```bash
git clone https://github.com/Moirania/nuonuo-parse.git
cd nuonuo-parse
export CHAQUOPY_BUILD_PYTHON=/path/to/python3.13
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

生成的 Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

若 SDK 不在默认位置，请在项目根目录创建 `local.properties` 并写入 `sdk.dir=/path/to/android-sdk`，或设置环境变量 `ANDROID_HOME`。Release 构建通过 `NUONUO_KEYSTORE`、`NUONUO_KEYSTORE_PASSWORD`、`NUONUO_KEY_ALIAS`、`NUONUO_KEY_PASSWORD` 环境变量传入签名配置；未配置时会回退为 debug 签名（发布版请使用正式 keystore 以便老用户覆盖升级和应用内更新签名校验）。

## 项目结构

```text
nuonuo-parse/
├── app/                    # 应用模块：Miuix 界面、主题、特色工具箱、更新检测与弹窗
│   └── src/main/
│       ├── kotlin/io/github/moirania/nuonuoparse/
│       │   ├── ui/         # AppRoot、解析页、下载页、设置页、登录页、特色工具弹窗、软件更新弹窗
│       │   ├── util/       # 文案去标签、Cookie 存储、yt-dlp 内核更新、字幕转换、二维码与直链工具、应用更新
│       │   ├── MainActivity.kt
│       │   ├── NuonuoApp.kt
│       │   └── AppPrefs.kt
│       ├── python/         # yt-dlp 桥接脚本（Chaquopy，支持 Cookie 与内核热切换）
│       └── res/            # Maple Mono CN 字体、二维码图片、启动图标
├── engine/                 # 引擎模块：YunX 解析与下载内核，以及直接移植的 YunX 登录页、原版分享详情页、网盘转存与媒体预览源码
├── LICENSES/               # 第三方许可证全文
├── LICENSE                 # AGPL-3.0
└── THIRD_PARTY_NOTICES.md  # 第三方组件说明
```

## 技术栈

- Kotlin 2.5、Jetpack Compose、Android Gradle Plugin 9.5
- Miuix 0.9.5（`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`）
- Material3（YunX 原版详情/预览/登录页使用，由 `MiuixMaterialThemeBridge` 映射到 Miuix 配色）
- Chaquopy 17.2.0 + Python 3.13 + yt-dlp 2026.12.12（支持在线更新）+ yt-dlp-ejs 0.9.0
- Room 2.8、OkHttp 4.12、Kotlinx Coroutines / Serialization
- Media3（ExoPlayer）1.4.1、Coil 3 3.0.4、multiplatform-markdown-renderer 0.35.0（README、Markdown 预览与更新弹窗更新内容）、ZXing Core 3.5.3
- Gopeed 内核桥接（来自 YunX）

## 致谢

- [YunX（云析）](https://github.com/CYQawa/YunX) — 解析与下载引擎，以及原版登录页、网盘分享详情页、文件多选/转存与媒体在线预览界面源码，Copyright (C) 2026 CYQawa，AGPL-3.0
- [link-downloader](https://github.com/MoyerZhang-Claude/link-downloader) — 特色功能设计参考（直链分享、二维码、批量解析、网页嗅探、Cookie 与内核更新思路），Copyright (C) MoyerZhang-Claude 及贡献者，GPL-3.0
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) 与 [yt-dlp-ejs](https://github.com/yt-dlp/ejs) — 通用视频解析引擎，The Unlicense
- [Chaquopy](https://github.com/chaquo/chaquopy) — 在 Android 上运行 Python，MIT
- [Miuix](https://github.com/compose-miuix-ui/miuix) — HyperOS 风格 Compose 组件库，Apache-2.0
- [Maple Mono](https://github.com/subframe7536/maple-font) — 默认界面字体 Maple Mono CN，SIL OFL 1.1
- [Media3](https://github.com/androidx/media)、[Coil](https://github.com/coil-kt/coil)、[multiplatform-markdown-renderer](https://github.com/mikepenz/multiplatform-markdown-renderer)、[ZXing](https://github.com/zxing/zxing) — Apache-2.0

## 许可协议

本项目以 [GNU Affero 通用公共许可证 v3.0](LICENSE)（AGPL-3.0-or-later）发布。你可以自由使用、修改和分发，但必须保留相同的开源许可，并在分发时提供对应的完整源代码。第三方组件的许可与版权声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 `LICENSES/` 目录。

## 免责声明

- 本软件仅供个人学习、研究与备份自己拥有合法访问权限的内容使用。
- 请勿将本软件用于侵犯他人著作权、隐私权或其他合法权益，以及任何违反当地法律法规的用途。
- 本软件按「现状」提供，不附带任何明示或暗示的担保；使用本软件产生的一切后果由使用者自行承担。
- 本软件永久免费且开源。任何形式的倒卖、付费代装均与作者无关。
