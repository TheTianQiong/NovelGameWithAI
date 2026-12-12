package com.novelgame.ai.core.net

data class HttpResult(
    val code: Int,
    val body: String,
    val error: String? = null,
) {
    val ok: Boolean get() = error == null && code in 200..299
}

/**
 * 跨平台 HTTP 抽象。onChunk 用于流式响应（SSE 原始文本片段）。
 */
interface HttpTransport {
    suspend fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String? = null,
        onChunk: ((String) -> Unit)? = null,
    ): HttpResult
}
