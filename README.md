# 叙界 · Xujie

由你自己的 AI 驱动的三端文字游戏平台。网页端 + Windows 桌面端 + 安卓端，一套 Kotlin 代码，桌面与手机端使用 Skia 原生渲染，不使用 Electron / WebView。

> 当前版本：`0.8.0(2026121501)` · 桌面 / 安卓 / WebAssembly 三端可编译运行
>
> GitHub：<https://github.com/TheTianQiong/NovelGameWithAI>

---

## 界面预览

![世界包](docs/screenshots/library.png)

![创角](docs/screenshots/create.png)

![游戏](docs/screenshots/game.png)

![手机端](docs/screenshots/mobile.png)

![设置分类](docs/screenshots/settings.png)

![AI 配置教程](docs/screenshots/ai-settings.png)

![服务商列表](docs/screenshots/ai-providers.png)

![人物页](docs/screenshots/characters.png)

![叙事长度](docs/screenshots/narrative-length.png)

![Token 统计](docs/screenshots/token-stats.png)

![存档管理](docs/screenshots/saves-settings.png)

![中途更换服务商提醒](docs/screenshots/provider-switch.png)

![加密世界包](docs/screenshots/sealed-pack.png)

![更新检查](docs/screenshots/update.png)

![手机端横向阅读](docs/screenshots/game-mobile.png)

![任务面板](docs/screenshots/quests.png)

![地图迷雾](docs/screenshots/map.png)

![对话图表](docs/screenshots/charts.png)

![Token 图表](docs/screenshots/token-charts.png)

![使用条款](docs/screenshots/terms.png)

![关于](docs/screenshots/about.png)

## 为什么省 Token

传统做法是让 AI 每回合手写整套 LaTeX 界面、状态卡和选项按钮，再在对话里重发全部历史与世界观。叙界把这些重复劳动搬到客户端：

| 做法 | 效果 |
|---|---|
| 客户端本地渲染面板 / 状态卡 / 选项 | AI 不再输出 LaTeX，每回合少 600~900 Token |
| AI 只返回增量数值，本地引擎结算 | 不重发完整状态，数值也不会漂移 |
| 固定系统提示词 + 前缀缓存 | 长提示词只计费一次（服务商支持时） |
| 只携带最近 N 回合，旧剧情压缩成档案 | 历史不无限增长 |
| 世界设定按关键词检索注入 | 不每回合重发整本设定 |
| 创角、开局选项本地完成 | 0 Token |
| 紧凑 JSON 协议（单字母键） | 输出约 80~150 Token/回合 |

游戏内会实时显示本局总 Token、缓存命中 Token、缓存命中率与调用次数；顶栏可打开总览，每个回合卡片也可点开该回合的输入 / 输出 / 缓存明细。已读剧情可设为纵向滚动，或横向翻页一次看一个回合。

## 核心特性

- **三端同构**：桌面（JVM + Skia）、安卓（Compose）、网页（Kotlin/Wasm + CanvasKit）。
- **不锁定模型**：OpenAI 兼容、Anthropic、Gemini，支持 DeepSeek / Kimi / 智谱 / 硅基流动 / OpenRouter / Ollama / LM Studio / 自建代理；支持流式 SSE。
- **数据主权**：对话、存档、API Key 只在本机；可选同步到你自己的 WebDAV 或 S3 兼容存储。平台没有服务器。
- **世界包驱动**：赛博、仙侠、克苏鲁、宫斗、悬疑……都通过普通 JSON 世界包接入，客户端不写死题材。
- **本地数值引擎**：属性、资源、状态、好感、物品、死亡判定全部在本地结算。
- **原生界面**：状态条、选项标签、地图危险等级均为本地组件；主题由世界包配色驱动。
- **外观可调**：跟随系统 / 白天 / 黑夜三种模式，世界原色、霓虹、青玉、纸卷、极简五种样式，无衬线 / 衬线字体、13–22sp 字号与 75%–110% 界面密度。
- **图标化界面**：设置、返回、菜单、发送、世界包等使用图标按钮；设置页改为竖向分类列表，点击进入详情，减少满屏文字。
- **设置转场**：分类与详情之间带滑入/淡出动画，可在「外观 · 动效」关闭，默认开启。
- **两种阅读方式**：已读剧情可纵向滚动，或横向翻页（左右滑动 / 上一轮 / 下一轮），适合窄屏；翻页使用稳定 key 与相邻页预加载。
- **选择留痕**：提交选项或自定义行动后，当前轮次会显示全部候选，已选项高亮并打勾，未选项变灰；自定义行动单独标记。
- **主页可收起**：世界包列表支持折叠，存档区在窄屏使用等宽整页横向轮播，桌面使用等宽横向列表。
- **AI 配置引导**：AI 服务页内置三步教程与常用平台 API Key 快速跳转链接。
- **服务商列表**：已有服务商以列表呈现，点击进入独立配置页，不再全部展开；可星标设为默认服务商。
- **存档级 AI**：新存档可选择服务商，也可跟随默认；游戏菜单与「设置 · 存档」可随时更换。已有剧情时更换会提示新服务商前缀缓存失效、未缓存 Token 与费用上升的风险。
- **设置 · 存档**：集中查看全部本地存档、回合数、Token、缓存命中率与当前服务商，可继续、更换 AI 或删除。
- **Token 统计**：汇总应用内全部存档的输入 / 输出 / 缓存命中 / 调用 / 回合，提供各存档 Token 构成、缓存命中饼图与明细列表。
- **世界包加密导出**：导出时可选择明文或加密；加密包在系统文件中只保存密文，导入后可正常游玩，但应用内不能查看、编辑或再次导出明文。作者需自行保留原始 JSON 源文件。
- **更新检查**：从 GitHub Releases 检查正式版 / 测试版，启动时自动检查（12 小时一次），支持国内加速前缀与一键打开下载包。
- **剧情一致性**：本地保存任务、NPC 状态、事件时间线与已解锁地点；历史按「玩家行动 → AI JSON」完整回放，减少人物和事件前后矛盾。
- **主线参考与偏离度**：世界包可定义多条可选主线（目标、阶段、偏离度）和支线偏离度；提示词按偏离度约束 AI 贴近主线，同时允许在范围内自由发挥，避免支线无限套娃。
- **主要配角故事线**：世界包 NPC 可填写性格、背景、个人故事线与角色偏离度，AI 会据此保持人设与个人线一致。
- **人物页**：记录主角从开场到现在遇到的所有人物与 NPC，汇总身份、阵营、地点、态度、好感、备注与故事线；支持自动标记已相遇人物，也可手动登记或补充。
- **任务面板**：随时查看全部进行中 / 已完成 / 失败任务。
- **地图迷雾**：当前位置用人物头像标记；未解锁区域模糊加锁，进入新区域后自动解锁。
- **信息栏停靠**：信息条可固定在自动 / 上方 / 下方 / 左侧 / 右侧。
- **缓存预热**：新开局可先预热固定提示词前缀；Anthropic 显式启用 `cache_control`，并压缩任务/NPC/时间线上下文。
- **输出方式**：可切换「逐字输出」与「整段显示」；整段模式等待完整回复后一次性出现，适合长段落或慢网络。
- **叙事长度**：每个存档可选精简 / 标准 / 详细 / 长篇（约 80 / 120 / 260 / 500 字），写入系统提示词；中途修改会提示前缀缓存失效。设置中可配置新存档默认值。
- **本地图表**：AI 可通过 `h` 输出柱状/折线/饼图/进度条数据，客户端用 Skia 绘制；Token 侧栏与总览也提供用量图表。
- **软件内更新**：Android 下载 APK 后直接调用系统安装器；Windows 打包版下载后解压并重启替换；设置页显示下载进度。
- **使用条款**：首次启动需同意，条款版本更新后再次提醒；不同意会退出。关于页可随时查看条款与 GitHub 项目。
- **Token 账本**：每局与每回合分别记录输入、输出、缓存命中与命中率；兼容 OpenAI、DeepSeek、Anthropic、Gemini 的缓存字段。
- **运行日志**：记录启动环境、导航、存档、AI 请求耗时与错误；可在设置中筛选、搜索、复制诊断报告，自动脱敏 API Key。
- **安卓原生细节**：边到边显示并避开状态栏 / 导航栏，支持系统返回键、边缘返回与预测性返回。
- **死亡不可逆**：等级压制、神经负荷、通缉度真实生效；AI 被明确要求不放水。

## 快速开始

### 环境

- JDK 17（`JAVA_HOME` 指向 17）
- Android SDK（安卓端）
- Node.js 18+ 与 npm（仅网页端构建）
- 首次构建建议检查 `settings.gradle.kts` 中的阿里云镜像；Gradle Wrapper 使用腾讯镜像

### 运行桌面端

```bash
./gradlew :composeApp:run
```

### 运行测试

```bash
./gradlew :composeApp:desktopTest
```

### 构建安卓 APK

```bash
./gradlew :composeApp:assembleDebug
# 产物：composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

### 构建网页端

```bash
./gradlew :composeApp:wasmJsBrowserDistribution
# 产物：composeApp/build/dist/wasmJs/productionExecutable
```

把该目录部署到任意静态托管（Nginx、Cloudflare Pages、对象存储）即可。注意：浏览器直连 AI API 受 **CORS** 限制，若服务商不允许跨域，请在设置里填写自建反向代理地址。

### 打包 Windows 桌面端

```bash
./gradlew :composeApp:packageDistributionForCurrentOS
```

若只想要免安装目录：

```bash
./gradlew :composeApp:createDistributable
# 产物：composeApp/build/compose/binaries/main/app/XujieNovelGame/
```

Windows 打包（包括 `createDistributable`）需要 WiX 3。国内网络可先把
`https://github.com/wixtoolset/wix3/releases/download/wix3112rtm/wix311-binaries.zip`
通过镜像下载并解压，然后：

```bash
WIX_PATH=C:/path/to/wix311 ./gradlew :composeApp:createDistributable \
  -Pcompose.desktop.application.downloadWix=false
```

详见 [docs/BUILD.md](docs/BUILD.md)。

## 第一次使用

1. 打开「设置 · AI 服务」，选择预设（例如 DeepSeek），填入自己的 API Key，点「测试连接」。
2. 回到首页，选一个世界包（内置《赛博纪元 · 意识囚笼》《青冥问道》）。
3. 本地创建角色、分配属性、选出身与道途——**全程不消耗 Token**。基础信息可一键随机生成，仍可逐项修改，最终由你点「开始」确认。
4. 开局序章与选项也是本地预置；选择后才会调用 AI 续写。
5. 想同步存档时，到「设置 · 云同步」配置 WebDAV 或 S3，手动备份或开启每 3 回合自动备份。WebDAV 会自动逐级创建缺失的远程目录（MKCOL）。备份同时包含外观、上下文、服务商公开参数等用户设置，但不含 API Key、鉴权头或云同步密码。
6. 遇到问题可到「设置 · 运行日志」查看详情，或「关于 · 反馈与诊断」复制脱敏诊断信息。

## 版本与产物命名

版本格式统一为 `主.次.修订(YYYYMMDDNN)`，例如 `0.8.0(2026121501)`：

- `0` 主版本，`7` 次版本，`0` 修订 / 编译次数
- `20261213` 为构建日期，`01` 为当天第几个构建
- 版本唯一来源：`composeApp/src/commonMain/kotlin/com/novelgame/ai/core/BuildInfo.kt`

`scripts/build_all.ps1` 会读取该文件并输出带版本号的产物：

```
release/Xujie-0.8.0-2026121501-android-debug.apk
release/Xujie-0.8.0-2026121501-web.zip
release/Xujie-0.8.0-2026121501-windows-x64.zip
```

## 目录

```
composeApp/
  src/commonMain/          共享业务与 UI
    core/model/            世界包、存档、状态、设置
    core/engine/           本地数值引擎
    core/ai/               提示词、协议解析、三种 API 客户端
    core/storage/          仓库抽象
    core/sync/             WebDAV / S3 SigV4 / 纯 Kotlin SHA-256
    ui/                    Compose 三端 UI
    data/BundledPacks.kt   内置世界包
  src/jvmMain/             桌面与安卓共享的文件存储、HTTP
  src/desktopMain/         Windows 入口
  src/androidMain/         安卓入口与清单
  src/wasmJsMain/          网页入口、IndexedDB、fetch
worldpacks/                可直接导入/编辑的世界包 JSON
docs/                      架构、协议、世界包、构建说明
```

## 文档

- [架构说明](docs/ARCHITECTURE.md)
- [回合协议](docs/PROTOCOL.md)
- [世界包格式](docs/WORLDPACK.md)
- [构建与发布](docs/BUILD.md)

## 字体

内置 Noto Sans SC 与 Noto Serif SC 子集（均为 SIL Open Font License 1.1），确保三端中文一致渲染，并提供无衬线 / 衬线两种阅读字形；许可证见 `FONT_LICENSE.txt`。

## 数据与隐私

- 桌面：`%APPDATA%\NovelGameAI\data\`
- 安卓：应用私有目录 `files/data/`
- 网页：浏览器 IndexedDB（数据库名 `novelgame`）
- 云同步上传存档、自定义世界包与不含密钥的用户设置，**不上传 API Key、鉴权头或云同步密码**
- 「导出全部数据」会包含 API Key，请勿分享导出文件

本项目不提供任何 AI 服务、账号体系或中转服务器。你与模型服务商之间的请求由客户端直接发起；游戏内容会发送给你选择的服务商，请阅读其隐私政策。

## 已知限制

- 网页端受 CORS 与浏览器存储配额限制，长局建议使用桌面或安卓端。网页端调用 WebDAV / S3 也需要存储端允许 CORS；桌面与安卓不受此限制。
- 网页端首次加载约 25MB（Skiko wasm + 应用 wasm + 两套中文字体 + 图标），建议开启 gzip / brotli。
- 手机端目前提供 Android；iOS 可使用同一 Compose Multiplatform 代码继续扩展。
- 世界包编辑器是原始 JSON 编辑器，后续会加入表单化编辑与校验提示。
- S3 仅实现 PUT/GET/DELETE，不依赖 LIST；云端清单由 `manifest.json` 维护。
- 云同步冲突策略为「较新的存档覆盖较旧的」；同一存档多端同时游玩可能互相覆盖。

## 许可

本项目为公开仓库，未附带开源许可证。使用前请自行确认第三方依赖（Compose Multiplatform、Kotlin、kotlinx 等）的许可条款。
