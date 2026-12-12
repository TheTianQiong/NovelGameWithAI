package com.novelgame.ai.core.util

import com.novelgame.ai.app.AppLog

actual fun installCrashHandler() {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        runCatching { AppLog.error("crash", "未捕获异常 · 线程 ${thread.name}", error) }
        previous?.uncaughtException(thread, error)
    }
}
