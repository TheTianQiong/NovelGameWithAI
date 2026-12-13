package com.novelgame.ai.core.ai

import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

internal class AnthropicClient(private val http: HttpTransport) {

    suspend fun chat(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit,
    ): AiResult {
        val url = Endpoints.anthropic(cfg.baseUrl)
        val system = messages.firstOrNull { it.role == "system" }?.content.orEmpty()
        val dialogue = messages.filter { it.role != "system" }
        val body = buildJsonObject {
            put("model", cfg.model)
            put("max_tokens", cfg.maxTokens)
            put("temperature", cfg.temperature)
            put("stream", cfg.stream)
            if (system.isNotBlank()) {
                // 显式缓存系统提示词前缀；Anthropic 需要 cache_control 才会启用前缀缓存
                put(
                    "system",
                    JsonArray(
                        listOf(
                            buildJsonObject {
                                put("type", "text")
                                put("text", system)
                                put(
                                    "cache_control",
                                    buildJsonObject { put("type", "ephemeral") },
                                )
                            }
                        )
                    ),
                )
            }
            val lastAssistant = dialogue.indexOfLast { it.role == "assistant" }
            put(
                "messages",
                JsonArray(
                    dialogue.mapIndexed { index, m ->
                        buildJsonObject {
                            put("role", if (m.role == "assistant") "assistant" else "user")
                            if (index == lastAssistant) {
                                // 在最近一条 AI 回复末尾再设一个断点，缓存完整历史前缀
                                put(
                                    "content",
                                    JsonArray(
                                        listOf(
                                            buildJsonObject {
                                                put("type", "text")
                                                put("text", m.content)
                                                put(
                                                    "cache_control",
                                                    buildJsonObject { put("type", "ephemeral") },
                                                )
                                            }
                                        )
                                    ),
                                )
                            } else {
                                put("content", JsonPrimitive(m.content))
                            }
                        }
                    }
                )
            )
        }
        val bodyText = AppJson.encodeToString(JsonObject.serializer(), body)
        val headers = buildMap {
            put("Content-Type", "application/json; charset=utf-8")
            put("anthropic-version", "2023-06-01")
            if (cfg.apiKey.isNotBlank()) put("x-api-key", cfg.apiKey)
            if (cfg.stream) put("Accept", "text/event-stream")
            putAll(cfg.extraHeaders)
        }

        if (!cfg.stream) {
            val res = http.request("POST", url, headers, bodyText)
            if (!res.ok) throw AiException(res.error ?: "请求失败", res.code)
            val obj = runCatching { AppJson.parseToJsonElement(res.body).jsonObject }.getOrNull()
                ?: throw AiException("无法解析响应: ${res.body.take(300)}")
            obj["error"]?.let { throw AiException("模型返回错误: ${it.toString().take(500)}") }
            val text = obj["content"]?.jsonArray?.mapNotNull { block ->
                val b = block as? JsonObject ?: return@mapNotNull null
                if (b["type"]?.jsonPrimitive?.contentOrNull == "text") {
                    b["text"]?.jsonPrimitive?.contentOrNull
                } else null
            }?.joinToString("").orEmpty()
            if (text.isBlank()) throw AiException("模型没有返回文本")
            val usage = obj["usage"]?.jsonObject
            val pt = usage?.get("input_tokens")?.jsonPrimitive?.intOrNull
            val ct = usage?.get("output_tokens")?.jsonPrimitive?.intOrNull
            val (hit, input) = parseCacheUsage(usage, pt)
            onDelta(text)
            return AiResult(text, pt, ct, hit, input)
        }

        val collected = StringBuilder()
        var promptTokens: Int? = null
        var completionTokens: Int? = null
        var cachedTokens: Int? = null
        var cacheInputTokens: Int? = null
        var streamError: String? = null
        val parser = SseParser { payload ->
            val obj = runCatching { AppJson.parseToJsonElement(payload).jsonObject }.getOrNull()
                ?: return@SseParser
            when (obj["type"]?.jsonPrimitive?.contentOrNull) {
                "message_start" -> {
                    val usage = obj["message"]?.jsonObject?.get("usage")?.jsonObject
                    promptTokens = usage?.get("input_tokens")?.jsonPrimitive?.intOrNull
                    completionTokens = usage?.get("output_tokens")?.jsonPrimitive?.intOrNull
                    val (hit, input) = parseCacheUsage(usage, promptTokens)
                    if (hit != null) cachedTokens = hit
                    if (input != null) cacheInputTokens = input
                }
                "content_block_delta" -> {
                    val text = obj["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                    if (!text.isNullOrEmpty()) {
                        collected.append(text)
                        runCatching { onDelta(text) }
                    }
                }
                "message_delta" -> {
                    val usage = obj["usage"]?.jsonObject
                    completionTokens = usage?.get("output_tokens")?.jsonPrimitive?.intOrNull ?: completionTokens
                    promptTokens = usage?.get("input_tokens")?.jsonPrimitive?.intOrNull ?: promptTokens
                    val (hit, input) = parseCacheUsage(usage, promptTokens)
                    if (hit != null) cachedTokens = hit
                    if (input != null) cacheInputTokens = input
                }
                "error" -> streamError = obj.toString().take(600)
            }
        }

        val res = http.request("POST", url, headers, bodyText) { chunk -> parser.feed(chunk) }
        parser.flush()
        if (!res.ok || res.error != null) throw AiException(res.error ?: "请求失败", res.code)
        streamError?.let { throw AiException("模型返回错误: $it") }
        if (collected.isEmpty()) throw AiException("模型没有返回内容")
        return AiResult(collected.toString(), promptTokens, completionTokens, cachedTokens, cacheInputTokens)
    }

    /**
     * Anthropic 的 usage 中 input_tokens 不含缓存读写；
     * 总输入 = input + cache_read + cache_creation，命中 = cache_read。
     */
    private fun parseCacheUsage(usage: JsonObject?, inputTokens: Int?): Pair<Int?, Int?> {
        if (usage == null) return null to null
        val read = usage["cache_read_input_tokens"]?.jsonPrimitive?.intOrNull
        val created = usage["cache_creation_input_tokens"]?.jsonPrimitive?.intOrNull
        if (read == null && created == null) return null to null
        val total = (inputTokens ?: 0) + (read ?: 0) + (created ?: 0)
        return (read ?: 0) to total
    }
}
