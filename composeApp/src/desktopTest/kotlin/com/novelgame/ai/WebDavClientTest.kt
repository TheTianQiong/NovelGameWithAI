package com.novelgame.ai

import com.novelgame.ai.core.model.WebDavConfig
import com.novelgame.ai.core.net.HttpResult
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.sync.WebDavClient
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

class WebDavClientTest {
    @Test
    fun createsRemoteDirectoriesBeforePut() = runBlocking {
        val calls = mutableListOf<Pair<String, String>>()
        val http = object : HttpTransport {
            override suspend fun request(
                method: String,
                url: String,
                headers: Map<String, String>,
                body: String?,
                onChunk: ((String) -> Unit)?,
            ): HttpResult {
                calls += method to url
                return HttpResult(201, "")
            }
        }
        val client = WebDavClient(
            http,
            WebDavConfig(url = "https://dav.example.com/dav", username = "u", password = "p", remoteDir = "Xujie"),
        )
        client.put("saves/s_1.json", "{}")

        assertTrue(
            calls.any { it.first == "MKCOL" && it.second.endsWith("/dav/Xujie/") },
            "应先创建远程根目录，实际请求：$calls",
        )
        assertTrue(
            calls.any { it.first == "MKCOL" && it.second.endsWith("/dav/Xujie/saves/") },
            "应先创建 saves 子目录，实际请求：$calls",
        )
        val put = calls.last { it.first == "PUT" }
        assertTrue(put.second.endsWith("/dav/Xujie/saves/s_1.json"), "PUT 地址错误：${put.second}")
    }
}
