package com.novelgame.ai.core.ai

import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

internal class GeminiClient(private val http: HttpTransport) {

    suspend fun chat(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit,
    ): AiResult {
        val url = Endpoints.gemini(cfg.baseUrl, cfg.model, cfg.stream, cfg.apiKey)
        val system = messages.firstOrNull { it.role == "system" }?.content.orEmpty()
        val dialogue = messages.filter { it.role != "system" }

        val body = buildJsonObject {
            if (system.isNotBlank()) {
                put(
                    "systemInstruction",
                    buildJsonObject {
                        put("parts", JsonArray(listOf(buildJsonObject { put("text", system) })))
                    }
                )
            }
            put(
                "contents",
                JsonArray(
                    dialogue.map { m ->
                        buildJsonObject {
                            put("role", if (m.role == "assistant") "model" else "user")
                            put("parts", JsonArray(listOf(buildJsonObject { put("text", m.content) })))
                        }
                    }
                )
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", cfg.temperature)
                    put("maxOutputTokens", cfg.maxTokens)
                    if (cfg.jsonMode) put("responseMimeType", "application/json")
                }
            )
        }
        val bodyText = AppJson.encodeToString(JsonObject.serializer(), body)
        val headers = buildMap {
            put("Content-Type", "application/json; charset=utf-8")
            if (cfg.apiKey.isNotBlank()) put("x-goog-api-key", cfg.apiKey)
            if (cfg.stream) put("Accept", "text/event-stream")
            putAll(cfg.extraHeaders)
        }

        if (!cfg.stream) {
            val res = http.request("POST", url, headers, bodyText)
            if (!res.ok) throw AiException(res.error ?: "请求失败", res.code)
            val obj = parse(res.body)
            obj["error"]?.let { throw AiException("模型返回错误: ${it.toString().take(500)}") }
            val text = extractText(obj)
            if (text.isBlank()) throw AiException("模型没有返回文本")
            val usage = obj["usageMetadata"]?.jsonObject
            val pt = usage?.get("promptTokenCount")?.jsonPrimitive?.intOrNull
            val ct = usage?.get("candidatesTokenCount")?.jsonPrimitive?.intOrNull
            val cached = usage?.get("cachedContentTokenCount")?.jsonPrimitive?.intOrNull
            onDelta(text)
            return AiResult(text, pt, ct, cached, if (cached != null) pt else null)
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
            obj["error"]?.let {
                streamError = it.toString().take(600)
                return@SseParser
            }
            val text = extractText(obj)
            if (text.isNotBlank()) {
                collected.append(text)
                runCatching { onDelta(text) }
            }
            val usage = obj["usageMetadata"]?.jsonObject
            promptTokens = usage?.get("promptTokenCount")?.jsonPrimitive?.intOrNull ?: promptTokens
            completionTokens = usage?.get("candidatesTokenCount")?.jsonPrimitive?.intOrNull ?: completionTokens
            usage?.get("cachedContentTokenCount")?.jsonPrimitive?.intOrNull?.let {
                cachedTokens = it
                cacheInputTokens = promptTokens
            }
        }

        val res = http.request("POST", url, headers, bodyText) { chunk -> parser.feed(chunk) }
        parser.flush()
        if (!res.ok || res.error != null) throw AiException(res.error ?: "请求失败", res.code)
        streamError?.let { throw AiException("模型返回错误: $it") }
        if (collected.isEmpty()) throw AiException("模型没有返回内容")
        return AiResult(collected.toString(), promptTokens, completionTokens, cachedTokens, cacheInputTokens)
    }

    private fun extractText(obj: JsonObject): String {
        val candidates = obj["candidates"] as? JsonArray ?: return ""
        return candidates.joinToString("") { c ->
            val parts = (c as? JsonObject)?.get("content")?.jsonObject?.get("parts") as? JsonArray
                ?: return@joinToString ""
            parts.mapNotNull { p -> (p as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                .joinToString("")
        }
    }

    private fun parse(body: String): JsonObject =
        runCatching { AppJson.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw AiException("无法解析响应: ${body.take(300)}")
}
