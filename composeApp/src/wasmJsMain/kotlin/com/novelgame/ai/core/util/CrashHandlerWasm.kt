package com.novelgame.ai.core.util

import com.novelgame.ai.app.AppLog
import kotlin.JsFun

@JsFun(
    """
    (onError) => {
        window.addEventListener('error', (e) => {
            const msg = (e && e.message ? e.message : 'unknown') + ' @ ' + (e && e.filename ? e.filename : '') + ':' + (e && e.lineno ? e.lineno : '');
            try { onError(msg); } catch (_) {}
        });
        window.addEventListener('unhandledrejection', (e) => {
            let msg = 'unhandled rejection';
            try { msg += ': ' + String(e.reason && e.reason.message ? e.reason.message : e.reason); } catch (_) {}
            try { onError(msg); } catch (_) {}
        });
    }
    """
)
private external fun jsInstallErrorHandler(onError: (String) -> Unit)

actual fun installCrashHandler() {
    jsInstallErrorHandler { message ->
        AppLog.error("crash", "浏览器未捕获异常：$message")
    }
}
