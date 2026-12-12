package com.novelgame.ai

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.novelgame.ai.app.AppEnv
import com.novelgame.ai.core.net.WasmHttp
import com.novelgame.ai.core.storage.IdbStore
import com.novelgame.ai.core.util.installCrashHandler
import kotlin.JsFun
import kotlinx.browser.document

@JsFun("() => navigator.userAgent")
private external fun browserAgent(): String

@JsFun("() => (navigator.language || '') + ' / ' + (navigator.platform || '')")
private external fun browserLocale(): String

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    installCrashHandler()
    val systemInfo = "UA=${browserAgent()} · ${browserLocale()}"
    ComposeViewport(document.body!!) {
        App(
            AppEnv(
                store = IdbStore(),
                http = WasmHttp(),
                platformName = "Web",
                dataDir = "IndexedDB",
                systemInfo = systemInfo,
            )
        )
    }
}
