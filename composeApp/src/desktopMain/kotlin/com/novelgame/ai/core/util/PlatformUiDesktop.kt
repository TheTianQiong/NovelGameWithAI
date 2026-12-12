package com.novelgame.ai.core.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // 桌面端无系统返回手势
}

@Composable
actual fun PlatformSystemBars(dark: Boolean) {
    // 桌面窗口无系统栏颜色控制
}

@Composable
actual fun Modifier.platformSafeInsets(): Modifier = this
