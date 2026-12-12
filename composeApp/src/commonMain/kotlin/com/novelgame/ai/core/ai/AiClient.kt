package com.novelgame.ai.core.ai

import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.net.HttpTransport

data class AiResult(
    val text: String,
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
    /** 服务商上报的缓存命中 token；未上报为 null */
    val cachedTokens: Int? = null,
    /** 参与缓存命中率计算的输入 token；未上报为 null */
    val cacheInputTokens: Int? = null,
)

class AiException(message: String, val code: Int = 0) : Exception(message)

class AiRouter(private val http: HttpTransport) {

    suspend fun chat(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit = {},
    ): AiResult {
        if (!cfg.configured) throw AiException("尚未配置 API 地址或模型")
        if (cfg.apiKey.isBlank() && !cfg.baseUrl.contains("localhost") && !cfg.baseUrl.contains("127.0.0.1")) {
            throw AiException("尚未填写 API Key")
        }
        return when (cfg.kind) {
            "anthropic" -> AnthropicClient(http).chat(cfg, messages, onDelta)
            "gemini" -> GeminiClient(http).chat(cfg, messages, onDelta)
            else -> OpenAiClient(http).chat(cfg, messages, onDelta)
        }
    }

    suspend fun test(cfg: ProviderConfig): AiResult {
        val probe = cfg.copy(
            maxTokens = 24,
            stream = false,
            jsonMode = false,
            temperature = 0.0,
        )
        return chat(probe, PromptBuilder.testMessages())
    }
}

internal object Endpoints {
    fun openAi(base: String): String {
        val b = base.trim().trimEnd('/')
        if (b.endsWith("/chat/completions")) return b
        if (Regex("/v\\d+[a-zA-Z]*$").containsMatchIn(b) || b.endsWith("/openai")) {
            return "$b/chat/completions"
        }
        return "$b/v1/chat/completions"
    }

    fun anthropic(base: String): String {
        val b = base.trim().trimEnd('/')
        if (b.endsWith("/messages")) return b
        if (b.endsWith("/v1")) return "$b/messages"
        return "$b/v1/messages"
    }

    fun gemini(base: String, model: String, stream: Boolean, key: String): String {
        val b = base.trim().trimEnd('/')
        val action = if (stream) "streamGenerateContent?alt=sse" else "generateContent"
        return "$b/models/$model:$action"
    }
}

internal class SseParser(private val onData: (String) -> Unit) {
    private val buffer = StringBuilder()
    private val data = StringBuilder()

    fun feed(chunk: String) {
        buffer.append(chunk)
        while (true) {
            val idx = buffer.indexOf('\n')
            if (idx < 0) break
            var line = buffer.substring(0, idx)
            buffer.deleteRange(0, idx + 1)
            if (line.endsWith('\r')) line = line.dropLast(1)
            handleLine(line)
        }
    }

    fun flush() {
        if (buffer.isNotEmpty()) {
            handleLine(buffer.toString())
            buffer.clear()
        }
        dispatch()
    }

    private fun handleLine(line: String) {
        if (line.isEmpty()) {
            dispatch()
            return
        }
        if (line.startsWith(":")) return
        if (line.startsWith("data:")) {
            val payload = line.removePrefix("data:").trim()
            if (data.isNotEmpty()) data.append('\n')
            data.append(payload)
        }
    }

    private fun dispatch() {
        if (data.isEmpty()) return
        val payload = data.toString()
        data.clear()
        if (payload.isNotBlank()) onData(payload)
    }
}
