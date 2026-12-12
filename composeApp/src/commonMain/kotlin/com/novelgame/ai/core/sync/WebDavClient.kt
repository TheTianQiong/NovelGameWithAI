package com.novelgame.ai.core.sync

import com.novelgame.ai.core.model.WebDavConfig
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.nowMillis
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
class WebDavClient(
    private val http: HttpTransport,
    private val cfg: WebDavConfig,
) : RemoteStore {

    private val ensured = mutableSetOf<String>()

    private val auth: String by lazy {
        val token = Base64.encode("${cfg.username}:${cfg.password}".encodeToByteArray())
        "Basic $token"
    }

    private fun fullUrl(path: String): String {
        val dir = cfg.remoteDir.trim().trim('/').ifBlank { "Xujie" }
        return joinUrl(cfg.url, "$dir/$path")
    }

    private suspend fun ensureDir(path: String) {
        for (dirPath in webDavDirPaths(cfg.remoteDir, path)) {
            if (dirPath in ensured) continue
            // 多数 WebDAV 服务要求集合 URL 以 / 结尾
            val url = joinUrl(cfg.url, dirPath).trimEnd('/') + "/"
            val res = http.request(
                "MKCOL",
                url,
                mapOf("Authorization" to auth),
            )
            when {
                res.ok || res.code == 405 || res.code == 301 || res.code == 302 -> ensured += dirPath
                res.code == 409 -> throw IllegalStateException(
                    "WebDAV 无法创建目录「$dirPath」：父目录不存在或服务器拒绝（HTTP 409）。请检查地址、目录与权限。"
                )
                else -> throw IllegalStateException(
                    "WebDAV 创建目录失败「$dirPath」：${res.error ?: "HTTP ${res.code}"}"
                )
            }
        }
    }

    override suspend fun test(): String {
        val probe = ".xujie-ping"
        val content = "ping ${nowMillis()}"
        put(probe, content)
        val back = get(probe)
        delete(probe)
        if (back != content) throw IllegalStateException("写入成功但读回内容不一致，请检查目录权限")
        return "WebDAV 连接正常"
    }

    override suspend fun put(path: String, content: String) {
        ensureDir(path)
        val res = http.request(
            "PUT",
            fullUrl(path),
            mapOf(
                "Authorization" to auth,
                "Content-Type" to "application/json; charset=utf-8",
            ),
            content,
        )
        if (!res.ok) throw IllegalStateException("WebDAV 写入失败: ${res.error ?: res.code}")
    }

    override suspend fun get(path: String): String? {
        val res = http.request(
            "GET",
            fullUrl(path),
            mapOf("Authorization" to auth),
        )
        if (res.code == 404) return null
        if (!res.ok) throw IllegalStateException("WebDAV 读取失败: ${res.error ?: res.code}")
        return res.body
    }

    override suspend fun delete(path: String) {
        http.request("DELETE", fullUrl(path), mapOf("Authorization" to auth))
    }
}

/**
 * 依次创建 remoteDir 与文件所在子目录。
 * remoteDir 为空时使用默认 Xujie，与 fullUrl 保持一致。
 */
fun webDavDirPaths(remoteDir: String, filePath: String): List<String> {
    val root = remoteDir.trim().trim('/').ifBlank { "Xujie" }
    val parts = buildList {
        addAll(root.split('/').filter { it.isNotBlank() })
        addAll(filePath.replace('\\', '/').split('/').dropLast(1).filter { it.isNotBlank() })
    }
    val out = mutableListOf<String>()
    var current = ""
    for (p in parts) {
        current = if (current.isEmpty()) p else "$current/$p"
        out += current
    }
    return out
}
