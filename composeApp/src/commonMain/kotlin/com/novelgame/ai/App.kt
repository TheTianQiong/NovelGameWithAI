package com.novelgame.ai

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.novelgame.ai.app.AppController
import com.novelgame.ai.app.AppEnv
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.app.Screen
import com.novelgame.ai.core.model.WorldTheme
import com.novelgame.ai.core.util.PlatformBackHandler
import com.novelgame.ai.core.util.PlatformSystemBars
import com.novelgame.ai.core.util.platformSafeInsets
import com.novelgame.ai.ui.components.LoadingOverlay
import com.novelgame.ai.ui.components.ToastHost
import com.novelgame.ai.ui.screens.GameScreen
import com.novelgame.ai.ui.screens.LibraryScreen
import com.novelgame.ai.ui.screens.NewGameScreen
import com.novelgame.ai.ui.screens.PackEditorScreen
import com.novelgame.ai.ui.screens.PacksScreen
import com.novelgame.ai.ui.screens.SavesScreen
import com.novelgame.ai.ui.screens.SettingsScreen
import com.novelgame.ai.ui.screens.TermsGate
import com.novelgame.ai.ui.theme.RealmBackground
import com.novelgame.ai.ui.theme.RealmTheme
import com.novelgame.ai.ui.theme.palette
import com.novelgame.ai.ui.theme.resolveTheme

@Composable
fun App(env: AppEnv) {
    val controller = remember(env) { AppController(env) }
    LaunchedEffect(controller) { controller.load() }

    CompositionLocalProvider(LocalApp provides controller) {
        val systemDark = isSystemInDarkTheme()
        val dark = when (controller.settings.themeMode) {
            "light" -> false
            "dark" -> true
            else -> systemDark
        }
        val baseTheme = controller.activePack?.theme
            ?: controller.packs.firstOrNull()?.theme
            ?: WorldTheme()
        val theme = resolveTheme(baseTheme, controller.settings.themeStyle, dark)
        val p = theme.palette()

        PlatformSystemBars(dark)
        PlatformBackHandler(
            enabled = controller.ready && !controller.needsTerms && !controller.termsDeclined &&
                controller.screen != Screen.Library,
            onBack = { controller.back() },
        )

        RealmTheme(
            theme = theme,
            fontScale = controller.settings.fontSize,
            uiScale = controller.settings.uiScale,
            fontFamilyId = controller.settings.fontFamilyId,
            systemFontAllowed = env.platformName != "Web",
            dark = dark,
        ) {
            RealmBackground(p) {
                Box(Modifier.fillMaxSize().platformSafeInsets()) {
                    when {
                        !controller.ready -> Splash(p)
                        controller.termsDeclined -> TermsGate(
                            p = p,
                            declined = true,
                            onAgree = {},
                            onDecline = { controller.declineTerms() },
                        )
                        controller.needsTerms -> TermsGate(
                            p = p,
                            declined = false,
                            onAgree = { controller.acceptTerms() },
                            onDecline = { controller.declineTerms() },
                        )
                        else -> when (val screen = controller.screen) {
                            Screen.Library -> LibraryScreen()
                            is Screen.NewGame -> NewGameScreen(screen.pack)
                            Screen.Game -> GameScreen()
                            Screen.Settings -> SettingsScreen()
                            Screen.Packs -> PacksScreen()
                            is Screen.PackEditor -> PackEditorScreen(screen.initial, screen.startText)
                            Screen.Saves -> SavesScreen()
                        }
                    }
                    ToastHost(controller.toast, p)
                    if (controller.globalBusy) LoadingOverlay(p)
                }
            }
        }
    }
}

@Composable
private fun Splash(p: com.novelgame.ai.ui.theme.Palette) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "叙界",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = p.accentBright,
            )
            Spacer(Modifier.height(6.dp))
            Text("正在载入本地存档…", style = MaterialTheme.typography.bodySmall, color = p.muted)
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(color = p.accentBright, strokeWidth = 2.dp)
        }
    }
}
