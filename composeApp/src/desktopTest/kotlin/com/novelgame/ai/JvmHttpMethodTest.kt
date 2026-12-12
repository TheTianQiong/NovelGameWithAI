package com.novelgame.ai

import com.novelgame.ai.core.net.JvmHttp
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JvmHttpMethodTest {
    @Test
    fun supportsWebDavMkcol() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(MockResponse().setResponseCode(201))
            val res = JvmHttp().request(
                method = "MKCOL",
                url = server.url("/dav/Xujie/").toString(),
                headers = mapOf("Authorization" to "Basic dGVzdA=="),
            )
            val request = server.takeRequest()
            assertEquals("MKCOL", request.method)
            assertEquals("/dav/Xujie/", request.path)
            assertTrue(res.ok, "MKCOL 应成功：${res.error}")
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun streamsSseBody() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "text/event-stream")
                    .setBody("data: {\"choices\":[{\"delta\":{\"content\":\"hi\"}}]}\n\ndata: [DONE]\n\n")
            )
            val chunks = StringBuilder()
            val res = JvmHttp().request(
                method = "POST",
                url = server.url("/v1/chat/completions").toString(),
                headers = mapOf("Content-Type" to "application/json"),
                body = "{}",
            ) { chunk -> chunks.append(chunk) }
            assertTrue(res.ok)
            assertTrue(chunks.toString().contains("data: [DONE]"), "流式回调应收到完整 SSE")
            assertEquals(chunks.toString(), res.body)
        } finally {
            server.shutdown()
        }
    }
}
