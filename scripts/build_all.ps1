# 叙界 · 三端构建脚本（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts/build_all.ps1
# 可选：先设置 $env:WIX_PATH 指向 WiX 3 目录，避免从 GitHub 下载。
# 版本号从 BuildInfo.kt 读取，产物统一输出到 release/。

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$buildInfoPath = Join-Path $root "composeApp/src/commonMain/kotlin/com/novelgame/ai/core/BuildInfo.kt"
$buildInfo = Get-Content -Raw $buildInfoPath
if ($buildInfo -notmatch 'VERSION\s*=\s*"([^"]+)"') { throw "无法从 BuildInfo.kt 读取 VERSION" }
$version = $Matches[1]
if ($buildInfo -notmatch 'BUILD\s*=\s*"([^"]+)"') { throw "无法从 BuildInfo.kt 读取 BUILD" }
$build = $Matches[1]
$tag = "$version-$build"
Write-Host "版本：$version($build)" -ForegroundColor Yellow

Write-Host "== 1/4 单元测试 ==" -ForegroundColor Cyan
& .\gradlew.bat :composeApp:desktopTest

Write-Host "== 2/4 安卓 APK ==" -ForegroundColor Cyan
& .\gradlew.bat :composeApp:assembleDebug

Write-Host "== 3/4 网页端 ==" -ForegroundColor Cyan
& .\gradlew.bat :composeApp:wasmJsBrowserDistribution

Write-Host "== 4/4 桌面免安装目录 ==" -ForegroundColor Cyan
if ($env:WIX_PATH) {
    & .\gradlew.bat :composeApp:createDistributable -Pcompose.desktop.application.downloadWix=false
} else {
    & .\gradlew.bat :composeApp:createDistributable
}

$release = Join-Path $root "release"
New-Item -ItemType Directory -Force -Path $release | Out-Null

$apkName = "Xujie-$tag-android-debug.apk"
$webName = "Xujie-$tag-web.zip"
$winName = "Xujie-$tag-windows-x64.zip"

Copy-Item (Join-Path $root "composeApp/build/outputs/apk/debug/composeApp-debug.apk") `
    (Join-Path $release $apkName) -Force

# 用 JDK 的 jar 打包，确保 zip 内使用 / 路径，Linux/macOS 解压也正常
$jar = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/jar.exe" } else { "jar" }
$webDir = Join-Path $root "composeApp/build/dist/wasmJs/productionExecutable"
$winDir = Join-Path $root "composeApp/build/compose/binaries/main/app/XujieNovelGame"
& $jar --create --no-manifest --file (Join-Path $release $webName) -C $webDir .
& $jar --create --no-manifest --file (Join-Path $release $winName) -C $winDir .

Write-Host ""
Write-Host "构建完成：" -ForegroundColor Green
Write-Host "  APK    : release/$apkName"
Write-Host "  Web    : release/$webName"
Write-Host "  Desktop: release/$winName"
Write-Host "  Raw    : composeApp/build/..."
