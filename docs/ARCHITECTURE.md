# 架构说明

## 1. 目标与约束

| 目标 | 实现 |
|---|---|
| 网页 / 桌面 / 手机三端 | Kotlin Multiplatform + Compose Multiplatform |
| 桌面与手机不使用浏览器内核 | 桌面 Skia（JVM）、安卓原生 Compose；无 Electron / WebView |
| 用户自带 AI | 客户端直连 OpenAI 兼容 / Anthropic / Gemini |
| 对话只存本地或用户自己的云 | 本地文件 / IndexedDB；可选 WebDAV / S3 |
| 尽量减少 Token | 本地界面 + 增量状态 + 提示词缓存 + 历史压缩 + 设定检索 |
| 多题材可扩展 | 世界包（JSON）驱动，客户端不写死规则 |

## 2. 运行时拓扑

```
┌─────────────────────┐      ┌─────────────────────┐      ┌─────────────────────┐
│ Windows (JVM/Skia)  │      │ Android (Compose)   │      │ Web (Wasm/Canvas)   │
│  FileStore          │      │  FileStore          │      │  IndexedDB          │
│  HttpURLConnection  │      │  HttpURLConnection  │      │  fetch              │
└──────────┬──────────┘      └──────────┬──────────┘      └──────────┬──────────┘
           │                            │                            │
           └───────────────┬────────────┴───────────────┬────────────┘
                           │                            │
                  ┌────────▼────────┐          ┌────────▼────────┐
                  │  commonMain     │          │ 用户自己的云     │
                  │  引擎 / 协议 / UI│          │ WebDAV / S3     │
                  └────────┬────────┘          └─────────────────┘
                           │ HTTPS（用户 Key，直连）
                  ┌────────▼──────────────────────────────────────┐
                  │ OpenAI 兼容 / Anthropic / Gemini / 本地 Ollama │
                  └───────────────────────────────────────────────┘
```

没有平台服务器。所有业务逻辑在客户端；云同步是可选的点对点备份。

## 3. 模块职责

### `core/model`

- `WorldPack`：世界包，包括主题、规则、数值定义、创角素材、NPC（性格 / 背景 / 个人故事线 / 偏离度）、地点、关键词设定、快捷指令、开场、可选主线参考与支线偏离度。
- `GameState`：权威状态。`values` 统一存放状态 / 属性 / 资源数值；`maxMods` 存放上限修正；`quests`、`npcs`（含是否相遇、初遇/最近时间、手动登记）、`timeline`、`unlockedPlaces` 保存任务、人物、事件与地图进度，全部随存档本地持久化。
- `SaveGame` / `GameTurn`：存档与回合。存档的 `providerId` 固定该局使用的服务商，空值跟随默认；每回合保存玩家输入、结构化响应、原始输出、输入 / 输出 / 缓存 Token、结算日志。
- `AppSettings`：服务商列表与默认服务商、上下文策略、云同步配置，外观（模式 / 样式 / 字体 / 字号 / 界面密度）与阅读方式（纵向 / 横向）。
- `TurnResponse`：解析后的 AI 回合结构。

### `core/engine`

`GameEngine` 是唯一修改数值的地方：

- 创建角色时应用出身 / 天赋修正，夹取到合法范围。
- 应用 AI 返回的 `d`（数值增量）、`c`（状态）、`i`（物品）、`r`（好感）、`f`（标记）。
- 死亡判定：`fatalAtZero` 状态归零即结局；高负荷类状态自动附加“过载 / 失控”。
- 生成紧凑状态行 `compactState()`，用于每回合发送给 AI。

AI 永远拿不到“直接改写完整状态”的权限，只能给变化量。这保证长局数值一致，也减少输入 Token。

### `core/ai`

- `PromptBuilder`：系统提示词 + 最近回合 + 动态上下文。
- `ResponseParser`：宽松解析紧凑 JSON、代码块、纯文本回退。
- `OpenAiClient` / `AnthropicClient` / `GeminiClient`：请求构造、SSE 解析、用量提取。
- `AiRouter`：按 `ProviderConfig.kind` 分发；测试连接使用低 Token 探针。

系统提示词在一次存档中保持不变，动态状态放在**最后一条用户消息**，从而让前面的长前缀更容易命中服务商缓存。历史同时包含玩家行动与 AI JSON；新开局可用极短请求预热前缀。Anthropic system 块与最近一条 assistant 消息带 `cache_control`，任务/NPC/时间线均设上限。

服务商按 `SaveGame.providerId` 解析，空值回落到 `AppSettings.activeProviderId`。更换服务商不会清空历史或状态，但新服务商没有已建立的前缀缓存；UI 在已有回合时必须先提示未缓存输入 Token 与费用上升的风险。

叙事长度 `SaveGame.narrativeLength` 决定系统提示词中 `n` 的句数与字数上限（精简 80 / 标准 120 / 详细 260 / 长篇 500 字），因此属于静态前缀的一部分；中途修改会改变系统提示词，需要提示缓存重建。新存档默认值来自 `AppSettings.defaultNarrativeLength`，旧存档缺省按标准处理。

系统提示词还会注入世界包的 `mainlines`（最多 5 条）、每条主线的偏离度、`sublineDeviation`，以及主要配角的性格、背景、个人故事线与角色偏离度。偏离度 0~100 分四档语义：≤20 严格、≤50 适度、≤80 宽松、>80 自由；支线规则要求一次只推进一个节点并避免支线无限套娃。无主线时不追加固定骨架。

### `core/storage`

`LocalStore` 是路径式键值接口：

- JVM（桌面 / 安卓）：`FileStore`，根目录为应用数据目录下的 `data/`。
- Web：`IdbStore`，IndexedDB 数据库 `novelgame`，object store `kv`。

`GameRepository` 在其上实现设置、世界包、存档的读写与导入导出。

加密世界包由 `core/crypto/PackSeal` 处理：ChaCha20 加密正文，HMAC-SHA256 校验，封装中保留 id / 名称 / 作者等公开元信息。磁盘、云同步与整包导出保存原始密文封装，只在内存中解密并标记 `WorldPack.sealed`，因此加密导入的包没有编辑与明文导出入口。它用于防止普通用户直接读取或改写源文件，不等同于不可逆的 DRM。

路径：

```
settings.json
packs/<packId>.json
saves/<saveId>.json
```

### `core/sync`

- `WebDavClient`：Basic Auth，PUT / GET / DELETE；上传前按路径逐级 MKCOL 自动创建缺失目录，失败会报告具体目录与 HTTP 状态。
- `S3Client`：SigV4（纯 Kotlin SHA-256 + HMAC），path-style / virtual-host。
- `SyncService`：云端 `manifest.json` 维护文件清单；备份上传存档、自定义世界包与不含密钥的用户设置（`settings.json`）；恢复按 `updatedAt` 取较新存档，并合并设置偏好而保留本机密钥与云凭据。
- HTTP：桌面/安卓使用 OkHttp（支持 WebDAV MKCOL 与 SSE 流），网页使用 `fetch`。

不使用对象存储 LIST 接口，兼容只允许 PUT/GET 的最小权限策略。

### `ui`

- `RealmTheme`：由世界包配色生成 Material3 主题；纯 Skia 绘制背景网格与光晕。
- `ThemePresets`：`world / neon / jade / paper / minimal` 五种样式，各自提供深色与浅色变体；与 `system / light / dark` 模式组合解析。
- 字体与密度：`LocalDensity` 同时承载字号（13–22sp）与界面密度（75%–110%），因此显式 sp、按钮、间距、卡片一起缩放；`LocalAppFont` 在无衬线、衬线、系统字体间切换。
- 屏幕：书库、创角、游戏、设置、世界包管理、JSON 编辑器、存档。设置首页为竖向分类列表，点击进入详情；`AnimatedContent` 负责进入/退出转场，可由设置关闭。设置包含 AI 服务（服务商列表 → 单项详情）、存档管理、Token 统计、外观、上下文、数据、云同步、更新、日志与关于。
- 启动门槛：`AppSettings.acceptedTermsVersion` 低于 `Terms.VERSION` 时显示 `TermsGate`，同意后写回版本；拒绝调用平台 `exitApp`。关于页可重新查看条款，设计原则/技术栈可折叠。
- 组件：状态卡、选项面板、关系面板、背包、地图、统计、模态框、输入栏、Token 明细；主要操作使用 Material 图标。
- 输出方式：`outputMode=stream` 逐字流式；`whole` 强制非流式请求，等待完整 JSON 后一次性显示。该设置覆盖服务商层的 stream 开关。
- 游戏阅读器：`vertical` 为连续滚动，`horizontal` 使用 `HorizontalPager` 一次显示一个回合，支持滑动、上一轮/下一轮与回到最新。每页使用稳定 key，并预加载相邻页。
- 选择留痕：每个已完成回合之后都保留该轮的已选/未选选项；已选项高亮打勾，未选项变灰；自定义行动单独标记。流式阶段在输出卡片中显示当前选择。
- 图表：AI 字段 `h` 只传图表数据（bar/line/pie/progress），`ui/components/Charts.kt` 本地绘制；Token 侧栏、总览和单回合详情复用同一套图表组件。
- 人物页：游戏菜单与快捷栏的「人物」汇总 `GameState.npcs` 中所有已相遇 / 手动登记人物，显示身份、阵营、地点、态度、好感、备注、相遇时间与设定故事线；支持手动登记、补全同名人物与移除手动人物。
- 任务与地图：任务面板读取本地 `quests`；地图用人物头像标记当前位置，未解锁地点模糊加锁。
- 信息栏停靠：`panelDock = auto/left/right/top/bottom`。宽屏左右为完整侧栏，窄屏左右为图标栏，上下为常驻状态条。
- 书库：世界包可折叠；窄屏存档使用整页横向轮播，桌面使用等宽横向列表。

桌面宽屏使用右侧状态栏；窄屏通过菜单打开状态面板。三端共用同一套 Compose UI。

### `core/update`

`UpdateService` 读取 GitHub Releases API，按 `stable / beta` 渠道筛选版本，使用 `主.次.修订(构建号)` 比较。可选加速前缀会同时用于 API 重试、发布页与资产下载链接；平台自动选择资产：

- Android：`.apk`
- Windows：文件名含 `windows` 的 `.zip/.exe/.msi`
- Web：文件名含 `web` 的 `.zip`

设置中的「更新」页负责渠道、自动检查、仓库地址与加速前缀；启动后 12 小时内最多自动检查一次，失败只写日志，不打断游戏。应用内下载由平台注入：

- Android：HttpURLConnection 下载 APK → FileProvider → 系统安装器。
- Windows 打包版：HttpClient 下载 ZIP → 解压 → PowerShell 脚本等待退出后覆盖应用目录并重启；开发运行只保存 ZIP。
- Web：锚点触发浏览器下载，无法自动替换静态托管文件。

### 版本与产物

`core/BuildInfo.kt` 是版本唯一来源，格式 `主.次.修订(YYYYMMDDNN)`，例如 `0.8.0(2026121501)`。Android `versionName`、桌面 `packageVersion`、日志与「关于」页均从这里取值；`scripts/build_all.ps1` 读取它并以 `Xujie-<版本>-<构建>-<平台>` 命名发布产物。

### 平台层

`AppEnv` 注入：

- `LocalStore`
- `HttpTransport`
- 平台名与数据目录

`PlatformUi` 提供平台外观与导航适配：Android 使用安全区 inset、系统栏图标明暗与 `BackHandler`（含预测性返回）；桌面与 Web 为空实现。`installCrashHandler()` 在桌面/安卓安装线程未捕获异常钩子，在网页监听 `error` 与 `unhandledrejection`，统一写入 `AppLog`。因此 `commonMain` 不包含平台 API；新增平台只需实现存储、HTTP、平台 UI、崩溃钩子与一个入口。

### `app/AppLog`

- 内存环形缓冲（2000 条）+ `logs/app.log` JSON Lines 持久化，700ms 防抖写入。
- 记录系统环境、导航、存档/世界包操作、AI 请求耗时与用量、云同步结果、异常堆栈。
- `diagnostics()` 生成版本、平台、数据目录、设置摘要与最近日志；API Key、Authorization、密码字段在写入前脱敏。
- 设置中的「运行日志」支持级别筛选、搜索、复制诊断与清空；「关于 · 反馈与诊断」提供一键复制入口。

## 4. 一回合的数据流

```
玩家点击选项 / 输入行动
        │
        ▼
GameSession.submit(action)
        │
        ├─ PromptBuilder.buildMessages(pack, save, action, contextTurns)
        │     ├─ system：世界规则 + 数值键 + NPC/地点（固定）
        │     ├─ history：最近 N 回合的 player / assistant(JSON)
        │     └─ user：compactState + 前情档案 + 长期记忆 + 相关设定 + 行动
        │
        ├─ AiRouter.chat(...) ──流式──▶ 更新 streamPreview
        │
        ├─ ResponseParser.parse(text, pack)
        │
        ├─ GameEngine.apply(pack, state, response)
        │     ├─ 夹取数值
        │     ├─ 物品 / 好感 / 状态 / 标记
        │     └─ 死亡判定
        │
        ├─ 写入 SaveGame（追加回合、用量、日志）
        ├─ GameRepository.saveGame（本地）
        ├─ maybeSummarize（每 N 回合压缩旧剧情）
        └─ maybeAutoBackup（可选，云同步）
```

失败时不会写入回合，玩家输入会回到输入框，可重试。

## 5. 存储模型

### 存档

```json
{
  "id": "s_...",
  "packId": "cyber-2187",
  "title": "灰烬 · 赛博纪元 · 意识囚笼",
  "createdAt": 0,
  "updatedAt": 0,
  "state": { "values": {...}, "maxMods": {...}, "conditions": [...], "relations": {...}, "inventory": [...] },
  "turns": [ {
    "player": "...", "response": {...}, "raw": "...", "logs": [...],
    "promptTokens": 0, "completionTokens": 0,
    "cachedTokens": 0, "cacheInputTokens": 0
  } ],
  "summary": "前情档案",
  "summarizedTurns": 12,
  "memories": ["..."],
  "usage": {
    "promptTokens": 0, "completionTokens": 0, "calls": 0,
    "savedEstimate": 0, "cachedTokens": 0, "cacheInputTokens": 0
  },
  "ending": null
}
```

### 设置

`settings.json` 包括服务商配置、上下文策略、云同步配置。API Key 明文存储在本机，导出时也会包含——界面有明确警告。

### 云同步清单

```json
{
  "app": "xujie",
  "version": 1,
  "updatedAt": 0,
  "saves": [ { "id": "s_...", "title": "...", "updatedAt": 0 } ],
  "packs": [ { "id": "custom-...", "title": "...", "updatedAt": 0 } ],
  "settingsUpdatedAt": 0
}
```

远端结构：

```
<remoteDir or prefix>/manifest.json
<remoteDir or prefix>/saves/<id>.json
<remoteDir or prefix>/packs/<id>.json
<remoteDir or prefix>/settings.json   # 不含密钥
```

## 6. 扩展点

| 扩展 | 方式 |
|---|---|
| 新题材 | 新增世界包 JSON；无需改代码 |
| 新 AI 服务 | 若兼容 OpenAI，直接填 Base URL；否则在 `core/ai` 增加客户端并在 `AiRouter` 分发 |
| 新平台（iOS/macOS/Linux） | 增加目标与入口，实现 `LocalStore` + `HttpTransport` |
| 新面板 | 在 `ui/components` 增加组件，世界包通过 `panel` 字段提示场景类型 |
| 新存储 | 实现 `LocalStore` |
| 新云存储 | 实现 `RemoteStore` 并接入 `SyncService` |

## 7. 安全与隐私

- 无平台后端、无遥测、无账号。
- API Key 仅保存在本机设置文件；云同步不上传设置。
- 网页端使用浏览器 IndexedDB；清除站点数据会删除本地存档。
- 导出文件包含明文密钥，界面会提示。
- 本项目不承诺对恶意世界包 JSON 做沙箱隔离；世界包只影响提示词与 UI 数据，不执行代码。

## 8. Token 账本

`SaveGame.usage` 记录：

- `promptTokens` / `completionTokens`：来自服务商 `usage`；缺失时按字符估算。
- `cachedTokens`：命中前缀缓存的输入 Token。
- `cacheInputTokens`：参与缓存计算的输入 Token（支持 OpenAI、DeepSeek、Anthropic 兼容字段的口径）。
- 命中率 = `cachedTokens / cacheInputTokens`，取整数百分比；无缓存字段时显示“—”。
- `calls`：本局调用次数（含摘要）。
- `savedEstimate`：按每回合 650 Token 的保守估计累计，仅用于界面展示，不代表真实账单。

每个 `GameTurn` 同时保存该回合的输入、输出、`cachedTokens`、`cacheInputTokens`；回合卡片可点开明细，顶栏可查看本局总览。实际费用以服务商账单为准。
