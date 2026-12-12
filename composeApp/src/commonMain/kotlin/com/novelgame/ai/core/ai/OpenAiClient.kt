package com.novelgame.ai.core.ai

import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

internal class OpenAiClient(private val http: HttpTransport) {

    suspend fun chat(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit,
    ): AiResult {
        val url = Endpoints.openAi(cfg.baseUrl)
        var useJsonMode = cfg.jsonMode
        var useStreamUsage = cfg.stream

        while (true) {
            val body = requestBody(cfg, messages, useJsonMode, useStreamUsage)
            val headers = buildMap {
                put("Content-Type", "application/json; charset=utf-8")
                if (cfg.apiKey.isNotBlank()) put("Authorization", "Bearer ${cfg.apiKey}")
                if (cfg.stream) put("Accept", "text/event-stream")
                putAll(cfg.extraHeaders)
            }

            if (cfg.stream) {
                val collected = StringBuilder()
                var promptTokens: Int? = null
                var completionTokens: Int? = null
                var cachedTokens: Int? = null
                var cacheInputTokens: Int? = null
                var streamError: String? = null
                val parser = SseParser { payload ->
                    if (payload.trim() == "[DONE]") return@SseParser
                    val obj = runCatching { AppJson.parseToJsonElement(payload).jsonObject }.getOrNull()
                        ?: return@SseParser
                    obj["error"]?.let {
                        streamError = it.toString().take(600)
                        return@SseParser
                    }
                    obj["usage"]?.jsonObjectOrNull()?.let { usage ->
                        promptTokens = usage["prompt_tokens"]?.jsonPrimitive?.intOrNull
                            ?: usage["input_tokens"]?.jsonPrimitive?.intOrNull
                            ?: promptTokens
                        completionTokens = usage["completion_tokens"]?.jsonPrimitive?.intOrNull
                            ?: usage["output_tokens"]?.jsonPrimitive?.intOrNull
                            ?: completionTokens
                        val (hit, input) = parseCacheUsage(usage, promptTokens)
                        if (hit != null) cachedTokens = hit
                        if (input != null) cacheInputTokens = input
                    }
                    val choice = obj["choices"]?.jsonArrayOrNull()?.firstOrNull()?.jsonObjectOrNull()
                        ?: return@SseParser
                    val delta = choice["delta"]?.jsonObjectOrNull()
                    val text = delta?.get("content")?.jsonPrimitive?.contentOrNull
                        ?: choice["message"]?.jsonObjectOrNull()?.get("content")?.jsonPrimitive?.contentOrNull
                    if (!text.isNullOrEmpty()) {
                        collected.append(text)
                        runCatching { onDelta(text) }
                    }
                }

                val res = http.request("POST", url, headers, body) { chunk -> parser.feed(chunk) }
                parser.flush()

                if (res.error != null || !res.ok) {
                    if (useJsonMode && res.code == 400 &&
                        (res.body.contains("response_format", true) || res.body.contains("json_object", true))
                    ) {
                        useJsonMode = false
                        continue
                    }
                    if (useStreamUsage && res.code == 400 &&
                        (res.body.contains("stream_options", true) || res.body.contains("include_usage", true))
                    ) {
                        useStreamUsage = false
                        continue
                    }
                    throw AiException(res.error ?: "请求失败", res.code)
                }
                streamError?.let { throw AiException("模型返回错误: $it") }
                if (collected.isEmpty()) {
                    throw AiException("模型没有返回内容（可能触发了内容过滤或额度不足）")
                }
                return AiResult(collected.toString(), promptTokens, completionTokens, cachedTokens, cacheInputTokens)
            } else {
                val res = http.request("POST", url, headers, body)
                if (!res.ok) {
                    if (useJsonMode && res.code == 400 &&
                        (res.body.contains("response_format", true) || res.body.contains("json_object", true))
                    ) {
                        useJsonMode = false
                        continue
                    }
                    throw AiException(res.error ?: "请求失败", res.code)
                }
                val obj = runCatching { AppJson.parseToJsonElement(res.body).jsonObject }.getOrNull()
                    ?: throw AiException("无法解析响应: ${res.body.take(300)}")
                obj["error"]?.let { throw AiException("模型返回错误: ${it.toString().take(500)}") }
                val choice = obj["choices"]?.jsonArrayOrNull()?.firstOrNull()?.jsonObjectOrNull()
                    ?: throw AiException("响应中没有 choices")
                val text = choice["message"]?.jsonObjectOrNull()?.get("content")?.jsonPrimitive?.contentOrNull
                    ?: throw AiException("响应中没有 content")
                val usage = obj["usage"]?.jsonObjectOrNull()
                val pt = usage?.get("prompt_tokens")?.jsonPrimitive?.intOrNull
                    ?: usage?.get("input_tokens")?.jsonPrimitive?.intOrNull
                val ct = usage?.get("completion_tokens")?.jsonPrimitive?.intOrNull
                    ?: usage?.get("output_tokens")?.jsonPrimitive?.intOrNull
                val (hit, input) = parseCacheUsage(usage, pt)
                if (text.isNotBlank()) onDelta(text)
                return AiResult(text, pt, ct, hit, input)
            }
        }
    }

    /**
     * 兼容 OpenAI / DeepSeek / 部分代理的缓存字段：
     * - OpenAI: prompt_tokens_details.cached_tokens
     * - DeepSeek: prompt_cache_hit_tokens / prompt_cache_miss_tokens
     * - Anthropic 兼容代理: cache_read_input_tokens / cache_creation_input_tokens
     */
    private fun parseCacheUsage(usage: JsonObject?, prompt: Int?): Pair<Int?, Int?> {
        if (usage == null) return null to null
        val details = usage["prompt_tokens_details"]?.jsonObjectOrNull()
        val hit = usage["prompt_cache_hit_tokens"]?.jsonPrimitive?.intOrNull
            ?: details?.get("cached_tokens")?.jsonPrimitive?.intOrNull
            ?: usage["cache_read_input_tokens"]?.jsonPrimitive?.intOrNull
        val miss = usage["prompt_cache_miss_tokens"]?.jsonPrimitive?.intOrNull
        val created = usage["cache_creation_input_tokens"]?.jsonPrimitive?.intOrNull
        if (hit == null && miss == null && created == null) return null to null
        val totalInput = prompt
            ?: usage["input_tokens"]?.jsonPrimitive?.intOrNull
            ?: (hit ?: 0) + (miss ?: 0)
        return (hit ?: 0) to totalInput
    }

    private fun requestBody(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        jsonMode: Boolean,
        streamUsage: Boolean,
    ): String {
        val obj = buildJsonObject {
            put("model", cfg.model)
            put("temperature", cfg.temperature)
            put("max_tokens", cfg.maxTokens)
            put("stream", cfg.stream)
            put(
                "messages",
                JsonArray(
                    messages.map { m ->
                        buildJsonObject {
                            put("role", m.role)
                            put("content", m.content)
                        }
                    }
                )
            )
            if (jsonMode) {
                put(
                    "response_format",
                    buildJsonObject { put("type", "json_object") }
                )
            }
            if (cfg.stream && streamUsage) {
                put(
                    "stream_options",
                    buildJsonObject { put("include_usage", true) }
                )
            }
        }
        return AppJson.encodeToString(JsonObject.serializer(), obj)
    }
}

internal fun kotlinx.serialization.json.JsonElement?.jsonObjectOrNull(): JsonObject? = this as? JsonObject
internal fun kotlinx.serialization.json.JsonElement?.jsonArrayOrNull(): JsonArray? = this as? JsonArray
