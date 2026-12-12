package com.novelgame.ai.core.net

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.JsFun
import kotlin.coroutines.resume

/**
 * 浏览器 fetch 实现。注意：目标 API 必须允许跨域（CORS）；
 * 若服务商禁止浏览器直连，可配置自建反向代理地址。
 */
class WasmHttp : HttpTransport {

    private val json = Json { encodeDefaults = true }

    override suspend fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
        onChunk: ((String) -> Unit)?,
    ): HttpResult = suspendCancellableCoroutine { cont ->
        val headersJson = json.encodeToString(headers)
        jsFetch(
            method.uppercase(),
            url,
            headersJson,
            body ?: "",
            body != null,
            { chunk -> runCatching { onChunk?.invoke(chunk) } },
            { status, text ->
                if (cont.isActive) {
                    cont.resume(
                        HttpResult(
                            code = status,
                            body = text,
                            error = if (status in 200..299) null else "HTTP $status · ${text.take(600)}",
                        ),
                    )
                }
            },
            { err ->
                if (cont.isActive) cont.resume(HttpResult(0, "", err))
            },
        )
    }
}

@JsFun(
    """
    (method, url, headersJson, body, hasBody, onChunk, onDone, onFail) => {
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 300000);
        const init = { method: method, headers: JSON.parse(headersJson), signal: controller.signal };
        if (hasBody) init.body = body;
        fetch(url, init).then(async (resp) => {
            if (!resp.body) {
                const t = await resp.text();
                if (onChunk) onChunk(t);
                clearTimeout(timer);
                onDone(resp.status, t);
                return;
            }
            const reader = resp.body.getReader();
            const dec = new TextDecoder('utf-8');
            let all = '';
            while (true) {
                const r = await reader.read();
                if (r.done) break;
                const s = dec.decode(r.value, { stream: true });
                all += s;
                if (onChunk) onChunk(s);
            }
            all += dec.decode();
            clearTimeout(timer);
            onDone(resp.status, all);
        }).catch((e) => {
            clearTimeout(timer);
            onFail(String(e && e.message ? e.message : e));
        });
    }
    """
)
external fun jsFetch(
    method: String,
    url: String,
    headersJson: String,
    body: String,
    hasBody: Boolean,
    onChunk: (String) -> Unit,
    onDone: (Int, String) -> Unit,
    onFail: (String) -> Unit,
)
