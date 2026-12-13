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

@JsFun("(url) => { window.open(url, '_blank', 'noopener,noreferrer'); }")
private external fun openWindow(url: String)

@JsFun(
    """
    (url, name) => {
        const a = document.createElement('a');
        a.href = url;
        a.download = name;
        a.rel = 'noopener';
        document.body.appendChild(a);
        a.click();
        a.remove();
    }
    """
)
private external fun downloadFile(url: String, name: String)

@JsFun(
    """
    () => {
        try { window.close(); } catch (_) {}
        setTimeout(() => { try { window.location.replace('about:blank'); } catch (_) {} }, 120);
    }
    """
)
private external fun closeWindow()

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
                openUrl = { url -> runCatching { openWindow(url) } },
                installUpdate = { url, fileName, onProgress ->
                    downloadFile(url, fileName)
                    onProgress(1f)
                    "已开始下载更新包。网页端无法自动替换，请解压新包覆盖静态托管目录。"
                },
                exitApp = { closeWindow() },
            )
        )
    }
}
