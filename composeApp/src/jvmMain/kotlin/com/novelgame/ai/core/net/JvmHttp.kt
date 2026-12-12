package com.novelgame.ai.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import java.util.concurrent.TimeUnit

/**
 * 桌面 / 安卓共用实现，基于 OkHttp。
 *
 * 之所以不用 HttpURLConnection：它只允许标准 HTTP 方法，WebDAV 的 MKCOL 会直接抛出
 * “Expected one of [OPTIONS, GET, HEAD, POST, PUT, DELETE, TRACE, PATCH]”。OkHttp
 * 允许 WebDAV 方法，并且能稳定读取 SSE 流。
 */
class JvmHttp(
    private val connectTimeoutMs: Int = 30_000,
    private val readTimeoutMs: Int = 300_000,
) : HttpTransport {

    private val client = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override suspend fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
        onChunk: ((String) -> Unit)?,
    ): HttpResult = withContext(Dispatchers.IO) {
        try {
            val callClient = if (onChunk != null) {
                client.newBuilder().readTimeout(0, TimeUnit.MILLISECONDS).build()
            } else {
                client
            }
            val requestBody = body?.toRequestBody(
                (headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value
                    ?: "application/json; charset=utf-8").toMediaType()
            )
            val builder = Request.Builder()
                .url(url)
                .method(method.uppercase(), requestBody)
            headers.forEach { (k, v) -> builder.header(k, v) }
            if (body != null && headers.keys.none { it.equals("Content-Type", true) }) {
                builder.header("Content-Type", "application/json; charset=utf-8")
            }

            callClient.newCall(builder.build()).execute().use { response ->
                val code = response.code
                val errorBody = if (code in 200..299) "" else response.body?.string().orEmpty()
                val content = if (code in 200..299) {
                    val source = response.body?.source()
                    if (onChunk != null && source != null) {
                        val all = StringBuilder()
                        val buffer = Buffer()
                        while (true) {
                            val read = source.read(buffer, 8192L)
                            if (read == -1L) break
                            if (read <= 0L) continue
                            val chunk = buffer.readUtf8()
                            all.append(chunk)
                            runCatching { onChunk(chunk) }
                        }
                        all.toString()
                    } else {
                        response.body?.string().orEmpty()
                    }
                } else {
                    errorBody
                }
                HttpResult(
                    code = code,
                    body = content,
                    error = if (code in 200..299) null else errorMessage(code, content),
                )
            }
        } catch (e: Exception) {
            HttpResult(0, "", e.message ?: e.toString())
        }
    }

    private fun errorMessage(code: Int, body: String): String {
        val snippet = body.trim().take(600)
        return if (snippet.isEmpty()) "HTTP $code" else "HTTP $code · $snippet"
    }
}
