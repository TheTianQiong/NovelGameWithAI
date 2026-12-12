# 叙界 · 三端构建脚本（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts/build_all.ps1
# 可选：先设置 $env:WIX_PATH 指向 WiX 3 目录，避免从 GitHub 下载。

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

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

Write-Host ""
Write-Host "构建完成：" -ForegroundColor Green
Write-Host "  APK    : composeApp/build/outputs/apk/debug/composeApp-debug.apk"
Write-Host "  Web    : composeApp/build/dist/wasmJs/productionExecutable/"
Write-Host "  Desktop: composeApp/build/compose/binaries/main/app/XujieNovelGame/"
