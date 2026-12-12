package com.novelgame.ai.core.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // 网页端由浏览器历史处理返回
}

@Composable
actual fun PlatformSystemBars(dark: Boolean) {
    // 网页端可继续用 CSS theme-color
}

@Composable
actual fun Modifier.platformSafeInsets(): Modifier = this
