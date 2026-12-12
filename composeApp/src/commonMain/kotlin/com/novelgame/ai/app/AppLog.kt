package com.novelgame.ai.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.storage.LocalStore
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.formatDate
import com.novelgame.ai.core.util.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data class LogEntry(
    val ts: Long = 0,
    val level: String = "INFO",
    val tag: String = "app",
    val message: String = "",
)

/**
 * 轻量运行日志：内存环形缓冲 + `logs/app.log` 持久化。
 *
 * 只记录排查所需的信息，不记录 API Key、Authorization 头或完整请求体。
 * 日志按 JSON Lines 保存，启动时自动载入，便于用户复制诊断报告。
 */
object AppLog {
    private const val FILE = "logs/app.log"
    private const val MAX_ENTRIES = 2000
    private const val MAX_MESSAGE = 4000

    var entries by mutableStateOf<List<LogEntry>>(emptyList())
        private set

    var initialized by mutableStateOf(false)
        private set

    private var store: LocalStore? = null
    private var scope: CoroutineScope? = null
    private var persistJob: Job? = null

    suspend fun init(store: LocalStore, scope: CoroutineScope) {
        this.store = store
        this.scope = scope
        if (!initialized) {
            initialized = true
            val existing = runCatching {
                store.read(FILE)?.lineSequence()
                    ?.filter { it.isNotBlank() }
                    ?.mapNotNull { line ->
                        runCatching { AppJson.decodeFromString<LogEntry>(line) }.getOrNull()
                    }
                    ?.toList()
                    .orEmpty()
            }.getOrDefault(emptyList())
            if (existing.isNotEmpty()) {
                entries = (existing + entries).takeLast(MAX_ENTRIES)
            }
        }
    }

    fun info(tag: String, message: String) = log("INFO", tag, message)
    fun warn(tag: String, message: String) = log("WARN", tag, message)
    fun error(tag: String, message: String, error: Throwable? = null) {
        val detail = if (error != null) {
            val stack = runCatching { error.stackTraceToString() }.getOrDefault("")
            "$message · ${error::class.simpleName}: ${error.message}\n${stack.take(2500)}"
        } else {
            message
        }
        log("ERROR", tag, detail)
    }

    fun log(level: String, tag: String, message: String) {
        val entry = LogEntry(
            ts = nowMillis(),
            level = level,
            tag = tag.take(32),
            message = redact(message).take(MAX_MESSAGE),
        )
        entries = (entries + entry).takeLast(MAX_ENTRIES)
        schedulePersist()
    }

    fun clear() {
        entries = emptyList()
        val currentStore = store ?: return
        persistJob?.cancel()
        persistJob = scope?.launch { runCatching { currentStore.write(FILE, "") } }
    }

    fun snapshot(minLevel: String = "INFO", query: String = ""): List<LogEntry> {
        val min = levelRank(minLevel)
        val q = query.trim()
        return entries.filter { levelRank(it.level) >= min && (q.isBlank() || it.message.contains(q, true) || it.tag.contains(q, true)) }
    }

    fun text(minLevel: String = "INFO", query: String = ""): String =
        snapshot(minLevel, query).joinToString("\n") { format(it) }

    fun format(entry: LogEntry): String =
        "${formatDate(entry.ts)} [${entry.level}] [${entry.tag}] ${entry.message}"

    fun diagnostics(settings: AppSettings, platform: String, dataDir: String): String = buildString {
        appendLine("叙界诊断报告")
        appendLine("版本：${com.novelgame.ai.core.BuildInfo.VERSION} (${com.novelgame.ai.core.BuildInfo.BUILD}) · ${com.novelgame.ai.core.BuildInfo.CHANNEL}")
        appendLine("平台：$platform")
        appendLine("数据目录：$dataDir")
        appendLine("时间：${formatDate(nowMillis())}")
        appendLine("设置：主题=${settings.themeMode}/${settings.themeStyle} · 字体=${settings.fontFamilyId}/${settings.fontSize}sp · 密度=${(settings.uiScale * 100).toInt()}%")
        appendLine("上下文：最近 ${settings.contextTurns} 回合 · 自动摘要=${settings.autoSummarize} · 摘要间隔=${settings.summarizeEvery}")
        appendLine("AI：${settings.active()?.let { "${it.name} / ${it.kind} / ${it.model}" } ?: "未配置"}")
        appendLine("云同步：${settings.cloud.mode} · 自动备份=${settings.cloud.autoBackup}")
        appendLine("日志条数：${entries.size}")
        appendLine("----- 最近日志 -----")
        append(text("DEBUG"))
    }

    private fun schedulePersist() {
        val currentStore = store ?: return
        val currentScope = scope ?: return
        persistJob?.cancel()
        persistJob = currentScope.launch {
            delay(700)
            val content = entries.joinToString("\n") { AppJson.encodeToString(LogEntry.serializer(), it) }
            runCatching { currentStore.write(FILE, content) }
        }
    }

    private fun levelRank(level: String): Int = when (level.uppercase()) {
        "DEBUG" -> 0
        "INFO" -> 1
        "WARN" -> 2
        "ERROR" -> 3
        else -> 1
    }

    private fun redact(raw: String): String {
        var text = raw
        text = text.replace(Regex("(?i)bearer\\s+[A-Za-z0-9._\\-]{8,}"), "Bearer ***")
        text = text.replace(Regex("sk-[A-Za-z0-9_\\-]{8,}"), "sk-***")
        text = text.replace(
            Regex("(?i)(authorization|api[_-]?key|secret[_-]?key|password)([\\\"']?\\s*[:=]\\s*[\\\"']?)([^\\\"'\\s,}]{3,})"),
            "$1$2***",
        )
        return text
    }
}
