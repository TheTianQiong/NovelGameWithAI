package com.novelgame.ai.ui.theme

import com.novelgame.ai.core.model.WorldTheme

/**
 * 软件级外观样式。世界包仍提供自己的深色配色；
 * 这里提供与题材无关的几套主题，并统一生成明/暗两套变体。
 */
data class ThemeStyleOption(val id: String, val label: String, val hint: String)

val ThemeStyles: List<ThemeStyleOption> = listOf(
    ThemeStyleOption("world", "跟随世界包", "使用世界包自带的配色，并自动生成浅色版"),
    ThemeStyleOption("neon", "霓虹", "深空黑 + 霓虹青，赛博感最强"),
    ThemeStyleOption("jade", "青玉", "墨绿与竹青，适合仙侠与东方题材"),
    ThemeStyleOption("paper", "宣纸", "暖纸色与墨色，适合历史、悬疑、文字阅读"),
    ThemeStyleOption("minimal", "极简", "低饱和中性色，长时间阅读不刺眼"),
)

fun resolveTheme(packTheme: WorldTheme, style: String, dark: Boolean): WorldTheme = when (style) {
    "neon" -> if (dark) NEON_DARK else lightVariant(NEON_DARK)
    "jade" -> if (dark) JADE_DARK else JADE_LIGHT
    "paper" -> if (dark) PAPER_DARK else PAPER_LIGHT
    "minimal" -> if (dark) MINIMAL_DARK else MINIMAL_LIGHT
    else -> if (dark) packTheme else lightVariant(packTheme)
}

/** 由世界包的深色主题推导一套浅色主题：保留世界包主色，其余使用可读性更高的浅色。 */
fun lightVariant(base: WorldTheme): WorldTheme = WorldTheme(
    bg = "#F4F6F8",
    panel = "#FFFFFF",
    panelAlt = "#EDF1F4",
    accent = base.accent,
    accentBright = base.accent,
    text = "#172028",
    muted = "#5E6C76",
    border = "#D2DCE3",
    danger = "#B3453B",
    gold = "#8F6B2A",
    pink = "#A95370",
    purple = "#65508C",
    green = "#4C7B62",
    blue = "#376C8E",
)

private val NEON_DARK = WorldTheme()

private val JADE_DARK = WorldTheme(
    bg = "#07110D",
    panel = "#0C1712",
    panelAlt = "#111E17",
    accent = "#4F7A62",
    accentBright = "#9FD8B4",
    text = "#D6E8DC",
    muted = "#7F9A8A",
    border = "#22382C",
    danger = "#B45B4E",
    gold = "#C8A96A",
    pink = "#D79AA8",
    purple = "#8E7BB0",
    green = "#8FBFA0",
    blue = "#7FA8C9",
)

private val JADE_LIGHT = WorldTheme(
    bg = "#F2F7F3",
    panel = "#FFFFFF",
    panelAlt = "#EAF2EC",
    accent = "#3E6B52",
    accentBright = "#2F5A44",
    text = "#16231B",
    muted = "#5E7466",
    border = "#CFE0D5",
    danger = "#A8443A",
    gold = "#8C6A2B",
    pink = "#A35E74",
    purple = "#6F5A8A",
    green = "#4C7B55",
    blue = "#476C88",
)

private val PAPER_DARK = WorldTheme(
    bg = "#171310",
    panel = "#211B16",
    panelAlt = "#2A221B",
    accent = "#B08A5E",
    accentBright = "#E0BE8E",
    text = "#EDE3D5",
    muted = "#9C8B78",
    border = "#3D3026",
    danger = "#B8544A",
    gold = "#D2A75E",
    pink = "#C9879B",
    purple = "#9079A8",
    green = "#7FA07E",
    blue = "#7D9DB5",
)

private val PAPER_LIGHT = WorldTheme(
    bg = "#F7F1E7",
    panel = "#FFFDF8",
    panelAlt = "#F0E7D8",
    accent = "#8A6A3F",
    accentBright = "#6E4E2A",
    text = "#2A2118",
    muted = "#7A6A58",
    border = "#DCCDB8",
    danger = "#A8443A",
    gold = "#8C6A2B",
    pink = "#A35E74",
    purple = "#6F5A8A",
    green = "#567A55",
    blue = "#476C88",
)

private val MINIMAL_DARK = WorldTheme(
    bg = "#111315",
    panel = "#181B1E",
    panelAlt = "#202428",
    accent = "#6E7F8A",
    accentBright = "#AEBEC8",
    text = "#E1E6E9",
    muted = "#8A959C",
    border = "#2C3338",
    danger = "#C05F55",
    gold = "#C9A45C",
    pink = "#C58AA0",
    purple = "#8B7BA8",
    green = "#86A98F",
    blue = "#7FA8C9",
)

private val MINIMAL_LIGHT = WorldTheme(
    bg = "#F5F6F7",
    panel = "#FFFFFF",
    panelAlt = "#ECEEF0",
    accent = "#4E616D",
    accentBright = "#344752",
    text = "#1B2024",
    muted = "#68757D",
    border = "#D5DBDF",
    danger = "#A8443A",
    gold = "#8C6A2B",
    pink = "#A35E74",
    purple = "#6F5A8A",
    green = "#567A55",
    blue = "#476C88",
)
