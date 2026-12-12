package com.novelgame.ai.core.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** 拦截系统返回（Android 返回键 / 边缘返回手势）。其他平台无操作。 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** 根据明暗主题调整系统状态栏 / 导航栏图标颜色。 */
@Composable
expect fun PlatformSystemBars(dark: Boolean)

/** 为状态栏、刘海、导航栏留出安全区域。桌面/网页无额外内边距。 */
@Composable
expect fun Modifier.platformSafeInsets(): Modifier
