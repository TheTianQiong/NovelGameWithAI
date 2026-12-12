# 叙界 0.2.0 · 发布说明

三端同构的 AI 文字游戏平台。

## 第三轮更新（设置、日志与可维护性）

- **字号真正生效**：字号改为通过 LocalDensity 全局缩放，所有显式 sp 文本、按钮、输入框一起变化，不再只影响 Material 默认样式。
- **界面密度**：新增 75%–110% 密度滑杆，连同按钮、间距、卡片、圆角一起缩放；默认 90%。
- **重新排版**：手机端世界包改为横向紧凑卡片；游戏区、图书馆、创角、设置、输入栏等间距整体收紧；设置页改为竖向分类列表，点击进入详情。
- **图标化**：设置、返回、菜单、发送、世界包、编辑、重试、存档等改为图标按钮或图标+文字，设置分类带专属图标。
- **已读剧情浏览**：新增「纵向滚动 / 横向翻页」设置。横向模式一次显示一个回合，支持左右滑动、上一轮 / 下一轮、回到最新，用户翻旧回合时不会被新回合强行拉走。
- **运行日志系统**：记录启动环境、导航、存档/世界包操作、AI 请求耗时与 Token、错误堆栈、云同步结果；`logs/app.log` 持久化，设置内可筛选、搜索、复制诊断报告、清空。日志自动脱敏 API Key、Authorization 与密码字段。
- **反馈诊断**：关于页新增「反馈与诊断」，一键复制版本、平台、数据目录、设置摘要与最近日志；桌面 / 安卓 / 浏览器均安装未捕获异常记录器。
- **WebDAV 修复**：改用 OkHttp，支持 MKCOL 等 WebDAV 方法，解决 `Expected one of [OPTIONS, GET, ...] but was MKCOL`；新增 MockWebServer 回归测试。
- **设置云同步**：备份清单新增 `settings.json`，同步外观、上下文、阅读方式与服务商公开参数；API Key、自定义鉴权头、WebDAV/S3 密码始终保留本机。
- **版本与 Git**：版本号统一为 `0.2.0`（Android versionCode 2），初始化 Git 仓库并建立首个版本标签。

## 第二轮更新

- **外观系统**：设置新增「外观」页，支持跟随系统 / 白天 / 黑夜，世界原色、霓虹、青玉、纸卷、极简五种样式，无衬线 / 衬线 / 系统字体，14–22sp 字号；全部界面即时生效。
- **Token 账本**：每局显示总 Token、缓存命中 Token、缓存命中率、调用次数、回合数、估算节省；每回合卡片可点击查看该回合输入 / 输出 / 缓存明细，顶栏可打开总览。兼容 OpenAI `cached_tokens`、DeepSeek `prompt_cache_hit_tokens`、Anthropic `cache_read_input_tokens`、Gemini `cachedContentTokenCount`。
- **WebDAV 自动建目录**：备份前逐级 MKCOL 创建根目录与 `saves/`、`packs/`；失败时给出具体路径与 HTTP 状态，不再只报“找不到目录”。
- **随机创角**：姓名、代号、性别、年龄、外貌可一键随机，仍可逐项修改，最终由玩家确认开始。
- **Android 系统适配**：边到边布局，安全区避开状态栏 / 导航栏；状态栏图标随深浅色切换；支持系统返回键、边缘返回与预测性返回。
- **移动端布局**：窄屏顶栏不再被用量胶囊挤压，改为独立紧凑用量条；创角页、设置页、服务商选择均适配窄屏。
- **衬线字体**：新增 Noto Serif SC 子集，阅读面板可选衬线字形；两套字体均随包分发。

## 已实现

- Kotlin Multiplatform + Compose Multiplatform：Windows 桌面、Android、Web（Wasm）。
- 桌面与 Android 不使用 Electron / WebView；界面由 Skia / 原生 Compose 渲染。
- 用户自备 AI：OpenAI 兼容、Anthropic、Gemini；内置 DeepSeek / Kimi / 智谱 / 硅基流动 / OpenRouter / OpenAI / Ollama / LM Studio / Claude / Gemini 预设。
- 流式 SSE、JSON 模式自动降级、连接测试、Token 与缓存用量统计。
- 本地数值引擎：状态、属性、资源、异常、好感、物品、等级、死亡判定。
- 紧凑回合协议：AI 只回 JSON 增量，面板/状态卡/选项由客户端渲染。
- 上下文管理：最近 N 回合、旧剧情自动压缩、关键词世界书检索、长期记忆。
- 创角与开局选项本地完成，0 Token。
- 世界包：内置赛博《意识囚笼》与仙侠《青冥问道》；JSON 导入/编辑/校验；主题配色驱动 UI。
- 本地存储：桌面/Android 文件、Web IndexedDB。
- 可选云同步：WebDAV、S3 兼容（SigV4，纯 Kotlin SHA-256/HMAC）。
- 数据导出/导入；API Key 本地保存；云同步不包含 Key。
- 中文字体内置（Noto Sans SC / Noto Serif SC 子集，SIL OFL）。

## 验证

- `desktopTest`：24 项测试，覆盖解析器、引擎夹取/死亡/物品、高负荷状态、紧凑状态行、SHA-256/HMAC、SSE 分片、内置世界包校验、WebDAV 自动建目录、OpenAI/DeepSeek 缓存用量解析、OkHttp MKCOL/流式读取、设置同步与日志脱敏。
- 三端编译通过：桌面 JVM、Android Debug、Wasm。
- 桌面免安装目录、Android Debug APK、Web 生产构建均成功。
- Web 使用无头 Edge + 本地 mock OpenAI SSE 完成一局，并在 390×844 视口检查书库、创角、游戏、状态弹窗、设置分类、字号/密度、图标按钮、横向翻页与 Token 详情。

## 已知限制

- 网页端直连 AI 受 CORS 限制；需要服务商支持或自建代理。
- 手机端目前提供 Android；iOS 可复用同一 Compose Multiplatform 代码继续扩展。
- 世界包编辑器目前是原始 JSON，后续可做表单化。
- WebDAV / S3 已实现但未对真实账号做端到端回归；建议先「测试连接」。
- 云同步冲突策略为较新覆盖较旧；多端同时游玩同一存档需谨慎。
- 导出文件包含明文 API Key，请勿分享。
- 缓存命中率依赖服务商在 `usage` 中返回缓存字段；不返回时显示“—”。
- Web 首次加载约 25MB（Skiko wasm + 应用 wasm + 两套中文字体 + 图标）。

## 构建产物

```
composeApp/build/outputs/apk/debug/composeApp-debug.apk
composeApp/build/dist/wasmJs/productionExecutable/
composeApp/build/compose/binaries/main/app/XujieNovelGame/
```
