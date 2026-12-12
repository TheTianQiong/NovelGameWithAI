package com.novelgame.ai.app

import androidx.compose.runtime.staticCompositionLocalOf
import com.novelgame.ai.core.model.WorldPack

sealed interface Screen {
    data object Library : Screen
    data class NewGame(val pack: WorldPack) : Screen
    data object Game : Screen
    data object Settings : Screen
    data object Packs : Screen
    data class PackEditor(val initial: WorldPack?, val startText: String = "") : Screen
    data object Saves : Screen
}

fun Screen.label(): String = when (this) {
    Screen.Library -> "书库"
    is Screen.NewGame -> "创角"
    Screen.Game -> "游戏"
    Screen.Settings -> "设置"
    Screen.Packs -> "世界包"
    is Screen.PackEditor -> "世界包编辑"
    Screen.Saves -> "存档"
}

val LocalApp = staticCompositionLocalOf<AppController> { error("AppController 未提供") }
