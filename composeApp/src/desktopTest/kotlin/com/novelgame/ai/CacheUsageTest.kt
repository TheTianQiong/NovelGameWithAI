package com.novelgame.ai

import com.novelgame.ai.core.ai.AnthropicClient
import com.novelgame.ai.core.ai.ChatMessage
import com.novelgame.ai.core.ai.OpenAiClient
import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.net.HttpResult
import com.novelgame.ai.core.net.HttpTransport
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CacheUsageTest {
    @Test
    fun openAiStreamParsesCachedTokens() = runBlocking {
        val sse = buildString {
            append("data: {\"choices\":[{\"delta\":{\"content\":\"{}\\n\"}}]}\n\n")
            append(
                "data: {\"choices\":[],\"usage\":{\"prompt_tokens\":100,\"completion_tokens\":20," +
                    "\"prompt_tokens_details\":{\"cached_tokens\":60}}}\n\n"
            )
            append("data: [DONE]\n\n")
        }
        val http = object : HttpTransport {
            override suspend fun request(
                method: String,
                url: String,
                headers: Map<String, String>,
                body: String?,
                onChunk: ((String) -> Unit)?,
            ): HttpResult {
                onChunk?.invoke(sse)
                return HttpResult(200, sse)
            }
        }
        val cfg = ProviderConfig(
            id = "test",
            name = "test",
            baseUrl = "https://example.com/v1",
            apiKey = "key",
            model = "model",
            jsonMode = false,
            stream = true,
        )
        val result = OpenAiClient(http).chat(cfg, listOf(ChatMessage("user", "hi"))) {}
        assertEquals(100, result.promptTokens)
        assertEquals(20, result.completionTokens)
        assertEquals(60, result.cachedTokens)
        assertEquals(100, result.cacheInputTokens)
    }

    @Test
    fun anthropicSystemUsesEphemeralCacheControl() = runBlocking {
        var requestBody = ""
        val http = object : HttpTransport {
            override suspend fun request(
                method: String,
                url: String,
                headers: Map<String, String>,
                body: String?,
                onChunk: ((String) -> Unit)?,
            ): HttpResult {
                requestBody = body.orEmpty()
                return HttpResult(
                    200,
                    """{"content":[{"type":"text","text":"{\"n\":\"x\"}"}],"usage":{"input_tokens":10,"output_tokens":2}}""",
                )
            }
        }
        val cfg = ProviderConfig(
            id = "claude",
            name = "Claude",
            kind = "anthropic",
            baseUrl = "https://api.anthropic.com",
            apiKey = "key",
            model = "claude",
            jsonMode = false,
            stream = false,
        )
        AnthropicClient(http).chat(
            cfg,
            listOf(ChatMessage("system", "固定世界规则"), ChatMessage("user", "行动")),
        ) {}
        assertTrue(requestBody.contains("cache_control"))
        assertTrue(requestBody.contains("ephemeral"))
    }

    @Test
    fun openAiParsesDeepSeekCacheFields() = runBlocking {
        val json = "{\"choices\":[{\"message\":{\"content\":\"{}\"}}],\"usage\":{" +
            "\"prompt_tokens\":100,\"completion_tokens\":20,\"prompt_cache_hit_tokens\":70," +
            "\"prompt_cache_miss_tokens\":30}}"
        val http = object : HttpTransport {
            override suspend fun request(
                method: String,
                url: String,
                headers: Map<String, String>,
                body: String?,
                onChunk: ((String) -> Unit)?,
            ): HttpResult = HttpResult(200, json)
        }
        val cfg = ProviderConfig(
            id = "test",
            name = "test",
            baseUrl = "https://example.com/v1",
            apiKey = "key",
            model = "model",
            jsonMode = false,
            stream = false,
        )
        val result = OpenAiClient(http).chat(cfg, listOf(ChatMessage("user", "hi"))) {}
        assertEquals(70, result.cachedTokens)
        assertEquals(100, result.cacheInputTokens)
    }
}
