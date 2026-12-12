package com.novelgame.ai.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelgame.ai.generated.resources.Res
import com.novelgame.ai.generated.resources.noto_sans_sc
import com.novelgame.ai.generated.resources.noto_serif_sc
import org.jetbrains.compose.resources.Font
import com.novelgame.ai.core.model.WorldTheme

data class Palette(
    val bg: Color,
    val panel: Color,
    val panelAlt: Color,
    val accent: Color,
    val accentBright: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val danger: Color,
    val gold: Color,
    val pink: Color,
    val purple: Color,
    val green: Color,
    val blue: Color,
) {
    fun kindColor(kind: String): Color = when (kind) {
        "risk", "combat" -> danger
        "chance", "hack" -> purple
        "relation" -> pink
        "market" -> gold
        "explore" -> green
        else -> blue
    }

    fun kindLabel(kind: String): String = when (kind) {
        "risk" -> "风险"
        "combat" -> "战斗"
        "chance" -> "机遇"
        "hack" -> "黑客"
        "relation" -> "关系"
        "market" -> "黑市"
        "explore" -> "探索"
        "story" -> "剧情"
        else -> "安全"
    }
}

fun parseColor(raw: String, fallback: Color): Color {
    val s = raw.trim().removePrefix("#").removePrefix("0x")
    return when (s.length) {
        6 -> {
            val v = s.toLongOrNull(16) ?: return fallback
            Color(v or 0xFF000000L)
        }
        8 -> {
            val v = s.toLongOrNull(16) ?: return fallback
            Color(v)
        }
        else -> fallback
    }
}

fun WorldTheme.palette(): Palette = Palette(
    bg = parseColor(bg, Color(0xFF080B11)),
    panel = parseColor(panel, Color(0xFF0D1117)),
    panelAlt = parseColor(panelAlt, Color(0xFF101823)),
    accent = parseColor(accent, Color(0xFF4A7C8E)),
    accentBright = parseColor(accentBright, Color(0xFF7FE0D4)),
    text = parseColor(text, Color(0xFFC8D6DC)),
    muted = parseColor(muted, Color(0xFF7A8A92)),
    border = parseColor(border, Color(0xFF22323F)),
    danger = parseColor(danger, Color(0xFFC05F55)),
    gold = parseColor(gold, Color(0xFFC9A45C)),
    pink = parseColor(pink, Color(0xFFD88FA5)),
    purple = parseColor(purple, Color(0xFF8B6FA8)),
    green = parseColor(green, Color(0xFF8FBFA0)),
    blue = parseColor(blue, Color(0xFF7FA8C9)),
)

val DefaultPalette: Palette = WorldTheme().palette()

val LocalAppFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
val LocalPalette = staticCompositionLocalOf { DefaultPalette }

@Composable
fun RealmTheme(
    theme: WorldTheme,
    fontScale: Float = 16f,
    uiScale: Float = 0.9f,
    fontFamilyId: String = "sans",
    dark: Boolean = true,
    systemFontAllowed: Boolean = true,
    content: @Composable () -> Unit,
) {
    val p = theme.palette()
    // 以 16sp 为基准，作用到 LocalDensity，确保显式 sp 与组件内文字一起缩放。
    val textScale = (fontScale / 16f).coerceIn(0.8f, 1.5f)
    val densityScale = uiScale.coerceIn(0.72f, 1.15f)
    val baseDensity = LocalDensity.current
    val colors = if (dark) darkColorScheme(
        primary = p.accentBright,
        onPrimary = p.bg,
        secondary = p.accent,
        background = p.bg,
        onBackground = p.text,
        surface = p.panel,
        onSurface = p.text,
        surfaceVariant = p.panelAlt,
        onSurfaceVariant = p.muted,
        outline = p.border,
        error = p.danger,
    ) else lightColorScheme(
        primary = p.accentBright,
        onPrimary = p.bg,
        secondary = p.accent,
        background = p.bg,
        onBackground = p.text,
        surface = p.panel,
        onSurface = p.text,
        surfaceVariant = p.panelAlt,
        onSurfaceVariant = p.muted,
        outline = p.border,
        error = p.danger,
    )
    val appFont = when {
        fontFamilyId == "serif" -> FontFamily(Font(Res.font.noto_serif_sc))
        fontFamilyId == "system" && systemFontAllowed -> FontFamily.Default
        else -> FontFamily(Font(Res.font.noto_sans_sc))
    }
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = appFont),
        headlineMedium = TextStyle(
            fontFamily = appFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            color = p.text,
        ),
        titleLarge = TextStyle(
            fontFamily = appFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            color = p.text,
        ),
        titleMedium = TextStyle(
            fontFamily = appFont,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            color = p.text,
        ),
        bodyLarge = TextStyle(
            fontFamily = appFont,
            fontSize = 16.sp,
            lineHeight = 25.sp,
            color = p.text,
        ),
        bodyMedium = TextStyle(
            fontFamily = appFont,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = p.text,
        ),
        bodySmall = TextStyle(
            fontFamily = appFont,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = p.muted,
        ),
        labelLarge = TextStyle(
            fontFamily = appFont,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = p.text,
        ),
        labelSmall = TextStyle(
            fontFamily = appFont,
            fontSize = 11.sp,
            color = p.muted,
        ),
    )
    val scaledDensity = Density(
        density = baseDensity.density * densityScale,
        fontScale = baseDensity.fontScale * textScale,
    )
    CompositionLocalProvider(
        LocalAppFont provides appFont,
        LocalPalette provides p,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

/** 深色底 + 极淡网格 + 顶部主题色光晕，三端纯 Skia 绘制。 */
@Composable
fun RealmBackground(palette: Palette, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(palette.bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val grid = palette.border.copy(alpha = 0.18f)
            val step = 48.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.72f, -size.height * 0.1f),
                    radius = size.width * 0.85f,
                ),
                size = size,
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, palette.bg.copy(alpha = 0.86f), palette.bg),
                    startY = size.height * 0.45f,
                    endY = size.height,
                ),
                size = size,
            )
        }
        content()
    }
}
