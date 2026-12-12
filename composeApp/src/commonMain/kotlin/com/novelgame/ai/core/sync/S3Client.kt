package com.novelgame.ai.core.sync

import com.novelgame.ai.core.model.S3Config
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.nowMillis
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * 兼容 S3 的对象存储客户端（SigV4，path-style / virtual-host style）。
 * 只需要 PUT / GET / DELETE，不依赖 LIST，云端目录清单由 manifest.json 维护。
 */
class S3Client(
    private val http: HttpTransport,
    private val cfg: S3Config,
) : RemoteStore {

    private val scheme: String
    private val host: String
    private val basePath: String

    init {
        val endpoint = cfg.endpoint.trim().trimEnd('/')
        scheme = if (endpoint.startsWith("https://", true)) "https" else "http"
        val rest = endpoint.removePrefix("https://").removePrefix("http://")
        host = rest.substringBefore('/')
        basePath = rest.substringAfter('/', "").trim('/')
        require(host.isNotBlank()) { "S3 Endpoint 无效" }
        require(cfg.bucket.isNotBlank()) { "S3 Bucket 未填写" }
    }

    private fun objectKey(path: String): String {
        val prefix = cfg.prefix.trim('/')
        return if (prefix.isEmpty()) path.trimStart('/') else "$prefix/${path.trimStart('/')}"
    }

    private data class Target(val url: String, val canonicalUri: String, val hostHeader: String)

    private fun target(path: String): Target {
        val encodedKey = encodePath(objectKey(path))
        return if (cfg.pathStyle) {
            val uri = buildString {
                if (basePath.isNotEmpty()) append('/').append(encodePath(basePath))
                append('/').append(encodePathSegment(cfg.bucket))
                append('/').append(encodedKey)
            }
            Target("$scheme://$host$uri", uri, host)
        } else {
            val uri = buildString {
                if (basePath.isNotEmpty()) append('/').append(encodePath(basePath))
                append('/').append(encodedKey)
            }
            Target("$scheme://${cfg.bucket}.$host$uri", uri, "${cfg.bucket}.$host")
        }
    }

    private fun amzDate(ms: Long): Pair<String, String> {
        val dt = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC)
        fun p(n: Int) = n.toString().padStart(2, '0')
        val date = "${dt.year}${p(dt.monthNumber)}${p(dt.dayOfMonth)}"
        val time = date + "T" + p(dt.hour) + p(dt.minute) + p(dt.second) + "Z"
        return time to date
    }

    private fun sign(
        method: String,
        t: Target,
        payloadHash: String,
        ms: Long,
    ): Map<String, String> {
        val (amz, date) = amzDate(ms)
        val canonicalHeaders = "host:${t.hostHeader}\nx-amz-content-sha256:$payloadHash\nx-amz-date:$amz\n"
        val signedHeaders = "host;x-amz-content-sha256;x-amz-date"
        val canonicalRequest = buildString {
            append(method).append('\n')
            append(t.canonicalUri).append('\n')
            append('\n') // query
            append(canonicalHeaders)
            append('\n')
            append(signedHeaders).append('\n')
            append(payloadHash)
        }
        val scope = "$date/${cfg.region.ifBlank { "auto" }}/s3/aws4_request"
        val stringToSign = buildString {
            append("AWS4-HMAC-SHA256\n")
            append(amz).append('\n')
            append(scope).append('\n')
            append(Sha256.hex(Sha256.hash(canonicalRequest.encodeToByteArray())))
        }
        val kDate = Sha256.hmac(("AWS4" + cfg.secretKey).encodeToByteArray(), date.encodeToByteArray())
        val kRegion = Sha256.hmac(kDate, cfg.region.ifBlank { "auto" }.encodeToByteArray())
        val kService = Sha256.hmac(kRegion, "s3".encodeToByteArray())
        val kSigning = Sha256.hmac(kService, "aws4_request".encodeToByteArray())
        val signature = Sha256.hex(Sha256.hmac(kSigning, stringToSign.encodeToByteArray()))
        val authorization =
            "AWS4-HMAC-SHA256 Credential=${cfg.accessKey}/$scope, SignedHeaders=$signedHeaders, Signature=$signature"
        return mapOf(
            "x-amz-date" to amz,
            "x-amz-content-sha256" to payloadHash,
            "Authorization" to authorization,
        )
    }

    override suspend fun test(): String {
        val probe = ".xujie-ping"
        val content = "ping ${nowMillis()}"
        put(probe, content)
        val back = get(probe)
        delete(probe)
        if (back != content) throw IllegalStateException("写入成功但读回内容不一致，请检查 Bucket 权限")
        return "S3 连接正常"
    }

    override suspend fun put(path: String, content: String) {
        val bytes = content.encodeToByteArray()
        val hash = Sha256.hex(Sha256.hash(bytes))
        val t = target(path)
        val headers = sign("PUT", t, hash, nowMillis()) + mapOf(
            "Content-Type" to "application/json; charset=utf-8",
        )
        val res = http.request("PUT", t.url, headers, content)
        if (!res.ok) throw IllegalStateException("S3 写入失败: ${res.error ?: res.code}")
    }

    override suspend fun get(path: String): String? {
        val emptyHash = Sha256.hex(Sha256.hash(ByteArray(0)))
        val t = target(path)
        val headers = sign("GET", t, emptyHash, nowMillis())
        val res = http.request("GET", t.url, headers)
        if (res.code == 404) return null
        if (!res.ok) throw IllegalStateException("S3 读取失败: ${res.error ?: res.code}")
        return res.body
    }

    override suspend fun delete(path: String) {
        val emptyHash = Sha256.hex(Sha256.hash(ByteArray(0)))
        val t = target(path)
        val headers = sign("DELETE", t, emptyHash, nowMillis())
        http.request("DELETE", t.url, headers)
    }
}
