package com.novelgame.ai

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.novelgame.ai.app.AppEnv
import com.novelgame.ai.core.BuildInfo
import com.novelgame.ai.core.net.JvmHttp
import com.novelgame.ai.core.storage.FileStore
import com.novelgame.ai.core.util.installCrashHandler
import java.io.File
import kotlin.system.exitProcess

fun main() {
    installCrashHandler()
    val baseDir = System.getenv("APPDATA")
        ?.let { File(it, "NovelGameAI") }
        ?: File(System.getProperty("user.home"), ".novelgameai")
    baseDir.mkdirs()
    val systemInfo = "OS=${System.getProperty("os.name")} ${System.getProperty("os.version")} " +
        "arch=${System.getProperty("os.arch")} java=${System.getProperty("java.version")}"

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "叙界 · AI 文字游戏 v${BuildInfo.DISPLAY}",
            state = rememberWindowState(width = 1180.dp, height = 800.dp),
        ) {
            App(
                AppEnv(
                    store = FileStore(baseDir.absolutePath),
                    http = JvmHttp(),
                    platformName = "Windows",
                    dataDir = baseDir.absolutePath,
                    systemInfo = systemInfo,
                    openUrl = { url ->
                        runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI(url)) }
                    },
                    installUpdate = { url, fileName, onProgress ->
                        downloadAndInstallDesktop(url, fileName, onProgress)
                    },
                    exitApp = { exitProcess(0) },
                )
            )
        }
    }
}
