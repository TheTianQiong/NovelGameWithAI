package com.novelgame.ai

import com.novelgame.ai.app.AppLog
import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.storage.MemoryStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLogTest {
    @Test
    fun redactsSecretsInLogsAndDiagnostics() = runBlocking {
        val store = MemoryStore()
        AppLog.init(store, this)
        AppLog.clear()
        AppLog.info(
            "ai",
            "key=sk-abcdef123456 Authorization: Bearer abcdefghijkl password=hunter2",
        )
        val text = AppLog.text("DEBUG")
        assertTrue(text.contains("[INFO]"), "应记录日志：$text")
        assertFalse(text.contains("abcdef123456"), "API Key 未脱敏：$text")
        assertFalse(text.contains("abcdefghijkl"), "Bearer Token 未脱敏：$text")
        assertFalse(text.contains("hunter2"), "密码未脱敏：$text")

        val diagnostics = AppLog.diagnostics(AppSettings(), "Test", "memory")
        assertTrue(diagnostics.contains("叙界诊断报告"))
        assertTrue(diagnostics.contains("版本："))
        assertFalse(diagnostics.contains("abcdef123456"))
        assertFalse(diagnostics.contains("hunter2"))
    }
}
