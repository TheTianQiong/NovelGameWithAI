# 构建与发布

## 1. 环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 17 | Gradle 使用 `JAVA_HOME`；不要用 JDK 26 跑构建 |
| Gradle | 8.14.5 | 已生成 Wrapper，分发地址为腾讯镜像 |
| Kotlin | 2.1.21 | 由 Gradle 插件管理 |
| Compose Multiplatform | 1.8.2 | 桌面 / 安卓 / Wasm |
| Android SDK | API 36 | `local.properties` 中配置 `sdk.dir` |
| Node.js | 18+ | 仅网页端；使用系统 npm |
| npm | 10+ | 已配置 `registry.npmmirror.com` |

国内网络下，`settings.gradle.kts` 已优先使用阿里云 Maven 镜像；Gradle Wrapper 使用腾讯镜像；`.npmrc` 使用 npmmirror。

桌面与安卓的 HTTP 使用 OkHttp 4.12；不要改回 `HttpURLConnection`——它不支持 WebDAV 的 MKCOL，会直接抛出 “Expected one of [OPTIONS, GET, …] but was MKCOL”。

## 2. 版本号与产物命名

版本格式：`主.次.修订(YYYYMMDDNN)`，例如 `0.6.0(2026121302)`。
唯一来源是 `composeApp/src/commonMain/kotlin/com/novelgame/ai/core/BuildInfo.kt`：

- `VERSION = "0.6.0"`
- `BUILD = "2026121302"`（构建日期 + 当日序号）
- `VERSION_CODE = 2026121302`（Android versionCode）
- `DISPLAY = "0.6.0(2026121302)"`

Android `versionName`、桌面 `packageVersion`、窗口标题、日志与关于页都应与它一致。
`scripts/build_all.ps1` 会自动读取这些值，并输出：

```
release/Xujie-0.6.0-2026121302-android-debug.apk
release/Xujie-0.6.0-2026121302-web.zip
release/Xujie-0.6.0-2026121302-windows-x64.zip
```

## 3. 常用命令

在项目根目录：

```bash
# 桌面端运行
./gradlew :composeApp:run

# 单元测试
./gradlew :composeApp:desktopTest

# 只编译
./gradlew :composeApp:compileKotlinDesktop
./gradlew :composeApp:compileDebugKotlinAndroid
./gradlew :composeApp:compileKotlinWasmJs

# 安卓 Debug APK
./gradlew :composeApp:assembleDebug

# 安卓 Release APK（未配置签名时是 unsigned）
./gradlew :composeApp:assembleRelease

# 网页端
./gradlew :composeApp:wasmJsBrowserDistribution

# Windows 安装包 / 免安装目录
./gradlew :composeApp:packageDistributionForCurrentOS
./gradlew :composeApp:createDistributable
```

## 4. 产物位置

| 产物 | 路径 |
|---|---|
| 安卓 Debug APK | `composeApp/build/outputs/apk/debug/composeApp-debug.apk` |
| 安卓 Release APK | `composeApp/build/outputs/apk/release/` |
| 网页端 | `composeApp/build/dist/wasmJs/productionExecutable/` |
| 桌面运行目录 | `composeApp/build/compose/binaries/main/app/` |
| 桌面安装包 | `composeApp/build/compose/binaries/main/` |

## 5. 网页端部署

1. 执行 `wasmJsBrowserDistribution`。
2. 将 `composeApp/build/dist/wasmJs/productionExecutable/` 全部文件上传到静态托管。
3. 确保服务器对 `.wasm` 返回 `application/wasm`，对 `.js` 返回 `application/javascript`。
4. 建议开启 gzip/brotli；Compose Wasm + 两套中文字体 + 图标使首次加载约 25MB，静态资源应设置长缓存。

### CORS

浏览器直接请求 AI API 受同源策略限制：

- DeepSeek、硅基流动等部分服务允许浏览器跨域；
- 若被拦截，在设置里把 Base URL 改成自己的反向代理（Nginx / Cloudflare Worker），由代理转发并补上 CORS 头；
- 本地 Ollama 需设置 `OLLAMA_ORIGINS=*` 或用代理。

代理示例（Nginx）：

```nginx
location /deepseek/ {
    proxy_pass https://api.deepseek.com/;
    proxy_set_header Host api.deepseek.com;
    add_header Access-Control-Allow-Origin *;
    add_header Access-Control-Allow-Headers *;
    if ($request_method = OPTIONS) { return 204; }
}
```

然后把 Base URL 填成 `https://你的域名/deepseek/v1`。

## 6. 安卓签名

默认 `assembleRelease` 生成未签名 APK。正式发布时在 `composeApp/build.gradle.kts` 中添加：

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("keystore/release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

不要把 keystore 与密码提交到仓库。

## 7. Windows 打包

Compose Desktop 使用 JDK 的 `jpackage`：

```bash
./gradlew :composeApp:packageDistributionForCurrentOS
```

- 生成 `.exe` / `.msi` 可能需要 WiX Toolset 3；
- 只需要免安装版时使用 `createDistributable`，把 `app/` 目录整体分发；
- 应用数据目录：`%APPDATA%\NovelGameAI\data\`。

## 8. 数据目录

| 平台 | 位置 |
|---|---|
| Windows | `%APPDATA%\NovelGameAI\data\` |
| Android | `/data/data/com.novelgame.ai/files/data/`（应用私有） |
| Web | IndexedDB 数据库 `novelgame`，store `kv` |

卸载应用会删除本地存档；重要存档请先导出或同步到云端。

## 9. 常见问题

### `Unsupported class file major version` / JDK 版本错误

Gradle 使用了 JDK 26。设置：

```bash
export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.20.8-hotspot"
```

或在 `gradle.properties` 中配置：

```properties
org.gradle.java.home=C:/Program Files/Eclipse Adoptium/jdk-17.0.20.8-hotspot
```

### Gradle Wrapper 下载失败

`gradle/wrapper/gradle-wrapper.properties` 已指向腾讯镜像：

```
https://mirrors.cloud.tencent.com/gradle/gradle-8.14.5-bin.zip
```

若仍失败，可改用华为镜像或本机已安装的 Gradle：

```bash
gradle :composeApp:run
```

### 网页端构建卡在 Yarn/Node 下载

项目已设置：

```properties
kotlin.js.yarn=false
kotlin.js.nodejs.download=false
```

并使用系统 `npm` 与 `.npmrc` 中的 npmmirror。确保 `node`、`npm` 在 PATH 中。

### Android SDK 路径错误

`local.properties`：

```properties
sdk.dir=C\:\\Users\\<用户名>\\AppData\\Local\\Android\\Sdk
```

### 中文显示为方块

三端已内置 Noto Sans SC 与 Noto Serif SC 子集（`composeResources/font/`），不依赖系统字体。若自行替换字体，请确认文件名与 `ui/theme/Theme.kt` 中的资源名一致，并保留 OFL 许可证。

### 模型不返回 JSON

- 确认「启用 JSON 模式」开启；
- 部分服务商不支持 `response_format`，客户端会自动去掉并重试；
- 仍失败时，解析器会把文本当作叙事，游戏不会中断；
- 可在设置中开启「显示协议原文」查看模型实际输出。

### 云同步失败

- WebDAV：客户端使用 OkHttp，会逐级创建缺失目录；若仍失败，确认账号可写、服务器支持 MKCOL，并检查报错中的具体目录与 HTTP 状态（409 通常是父目录或权限问题）；
- S3：确认 endpoint / region / bucket / AK / SK 正确；多数兼容服务需要 path-style；签名时间依赖本机时钟，请校准系统时间；
- 云端保存存档、自定义世界包与不含密钥的用户设置，不保存 API Key、鉴权头或云同步密码。

### 构建时出现 Hierarchy Template 警告

`jvmMain` 是桌面与安卓共享的自定义源集，Kotlin 默认层级模板会提示显式 `dependsOn`。当前构建不受影响；后续可改为复制平台代码或关闭默认模板。

## 10. 版本发布检查清单

- [ ] `./gradlew :composeApp:desktopTest` 通过
- [ ] 桌面端手动跑一局（含创角、选项、自由输入、读档）
- [ ] 安卓真机跑一局（键盘、滚动、存档、状态栏安全区、系统/边缘返回）
- [ ] 网页端在 Chrome / Edge 跑一局（CORS、IndexedDB）
- [ ] 更新 `BuildInfo.VERSION` / `BUILD`、`versionName` / `versionCode`、桌面 `packageVersion` 与 README
- [ ] `git tag vX.Y.Z-YYYYMMDDNN` 并推送标签（如 `v0.6.0-2026121302`）
- [ ] 确认未把 `local.properties`、API Key、导出文件提交到仓库

### Binaryen 下载失败（Wasm 构建）

Kotlin/Wasm 优化器需要从 GitHub Releases 下载 Binaryen。根 `build.gradle.kts` 已把下载地址改到 `https://ghfast.top/https://github.com/WebAssembly/binaryen/...`。

若该镜像失效：

1. 手动下载 `binaryen-version_120-x86_64-windows.tar.gz` 并解压；
2. 在根 `build.gradle.kts` 的 `kotlinBinaryen` 配置里改为 `download = false`、`command = "C:/path/to/wasm-opt.exe"`；
3. 或把 `downloadBaseUrl` 换成其他可用的 GitHub 加速镜像。

缓存位置：`~/.gradle/binaryen/`。

### Windows 打包提示：WiX

Compose Desktop 的 Windows 安装包与 `createDistributable` 会检查 WiX 3。若 GitHub 下载失败：

1. 通过镜像下载 `wix311-binaries.zip` 并解压到例如 `C:/wix311`；
2. 结束 Gradle daemon：`gradle --stop`；
3. 带环境变量构建：

```bash
WIX_PATH=C:/wix311 ./gradlew :composeApp:createDistributable \
  -Pcompose.desktop.application.downloadWix=false
```

产物目录：`composeApp/build/compose/binaries/main/app/XujieNovelGame/`。
