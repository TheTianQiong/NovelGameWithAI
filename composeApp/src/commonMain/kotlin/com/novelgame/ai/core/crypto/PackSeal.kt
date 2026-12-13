package com.novelgame.ai.core.crypto

import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.sync.Sha256
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.PrettyJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random

/**
 * 世界包加密封装：ChaCha20 + HMAC-SHA256，纯 Kotlin，三端一致。
 *
 * 说明：客户端必须能解密才能游玩，因此这是防止普通用户直接查看/改写源文件的
 * 封装格式，而不是对抗逆向工程的强版权保护。加密包在磁盘上只保存密文。
 */
object PackSeal {

    const val FORMAT = "xujie-sealed-pack"
    private const val VERSION = 1
    /** 派生生包密钥的应用级主材料；只用于混淆，不应写入文档或日志。 */
    private const val MASTER = "Xujie/WorldPack/Seal/2026-12/v1/6f2c9a71d4e8"

    @Serializable
    data class Envelope(
        val format: String,
        val version: Int = VERSION,
        val id: String = "",
        val name: String = "",
        val author: String = "",
        val nonce: String = "",
        val mac: String = "",
        val data: String = "",
        val createdAt: Long = 0,
    )

    @OptIn(ExperimentalEncodingApi::class)
    fun seal(pack: WorldPack, createdAt: Long = 0): String {
        val plain = AppJson.encodeToString(WorldPack.serializer(), pack.copy(sealed = false))
        return sealRaw(plain, pack.id, pack.name, pack.author, createdAt)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun sealRaw(plain: String, id: String, name: String, author: String, createdAt: Long = 0): String {
        val nonce = Random.nextBytes(ByteArray(12))
        val (encKey, macKey) = keys(id)
        val cipher = chacha20(encKey, nonce, plain.encodeToByteArray())
        val nonceText = Base64.encode(nonce)
        val dataText = Base64.encode(cipher)
        val mac = Sha256.hmac(macKey, macInput(id, nonceText, dataText))
        val envelope = Envelope(
            format = FORMAT,
            version = VERSION,
            id = id,
            name = name,
            author = author,
            nonce = nonceText,
            mac = Base64.encode(mac),
            data = dataText,
            createdAt = createdAt,
        )
        return PrettyJson.encodeToString(Envelope.serializer(), envelope)
    }

    fun isSealed(raw: String): Boolean = runCatching {
        val obj = AppJson.parseToJsonElement(raw.trim()).jsonObject
        obj["format"]?.jsonPrimitive?.content == FORMAT
    }.getOrDefault(false)

    /** 读取明文字段（不验证 MAC），用于列表和文件名。 */
    fun metadata(raw: String): Envelope? = runCatching {
        val env = AppJson.decodeFromString(Envelope.serializer(), raw.trim())
        if (env.format != FORMAT) null else env
    }.getOrNull()

    @OptIn(ExperimentalEncodingApi::class)
    fun open(raw: String): WorldPack? = runCatching {
        val env = AppJson.decodeFromString(Envelope.serializer(), raw.trim())
        if (env.format != FORMAT || env.version != VERSION) return null
        val nonce = Base64.decode(env.nonce)
        val data = Base64.decode(env.data)
        val mac = Base64.decode(env.mac)
        if (nonce.size != 12 || mac.size != 32) return null
        val (encKey, macKey) = keys(env.id)
        val expected = Sha256.hmac(macKey, macInput(env.id, env.nonce, env.data))
        if (!constantTimeEquals(expected, mac)) return null
        val plain = chacha20(encKey, nonce, data).decodeToString()
        val pack = AppJson.decodeFromString(WorldPack.serializer(), plain)
        pack.copy(sealed = true)
    }.getOrNull()

    private fun keys(id: String): Pair<ByteArray, ByteArray> {
        val master = MASTER.encodeToByteArray()
        val enc = Sha256.hmac(master, "enc|$id".encodeToByteArray())
        val mac = Sha256.hmac(master, "mac|$id".encodeToByteArray())
        return enc to mac
    }

    private fun macInput(id: String, nonce: String, data: String): ByteArray =
        "$FORMAT|$VERSION|$id|$nonce|$data".encodeToByteArray()

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }

    // ---- ChaCha20 (RFC 8439) ----

    private fun chacha20(key: ByteArray, nonce: ByteArray, input: ByteArray): ByteArray {
        require(key.size == 32) { "key must be 32 bytes" }
        require(nonce.size == 12) { "nonce must be 12 bytes" }
        val keyWords = IntArray(8) { leWord(key, it * 4) }
        val nonceWords = IntArray(3) { leWord(nonce, it * 4) }
        val out = ByteArray(input.size)
        var counter = 1
        var offset = 0
        while (offset < input.size) {
            val block = block(keyWords, counter, nonceWords)
            val n = minOf(64, input.size - offset)
            for (i in 0 until n) {
                out[offset + i] = (input[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            offset += n
            counter++
        }
        return out
    }

    private fun block(key: IntArray, counter: Int, nonce: IntArray): ByteArray {
        val state = IntArray(16)
        state[0] = 0x61707865
        state[1] = 0x3320646e
        state[2] = 0x79622d32
        state[3] = 0x6b206574
        key.copyInto(state, 4)
        state[12] = counter
        nonce.copyInto(state, 13)
        val x = state.copyOf()
        repeat(10) {
            quarter(x, 0, 4, 8, 12)
            quarter(x, 1, 5, 9, 13)
            quarter(x, 2, 6, 10, 14)
            quarter(x, 3, 7, 11, 15)
            quarter(x, 0, 5, 10, 15)
            quarter(x, 1, 6, 11, 12)
            quarter(x, 2, 7, 8, 13)
            quarter(x, 3, 4, 9, 14)
        }
        for (i in 0 until 16) x[i] += state[i]
        val bytes = ByteArray(64)
        for (i in 0 until 16) {
            val v = x[i]
            bytes[i * 4] = (v and 0xff).toByte()
            bytes[i * 4 + 1] = ((v ushr 8) and 0xff).toByte()
            bytes[i * 4 + 2] = ((v ushr 16) and 0xff).toByte()
            bytes[i * 4 + 3] = ((v ushr 24) and 0xff).toByte()
        }
        return bytes
    }

    private fun quarter(x: IntArray, a: Int, b: Int, c: Int, d: Int) {
        x[a] += x[b]; x[d] = rotl(x[d] xor x[a], 16)
        x[c] += x[d]; x[b] = rotl(x[b] xor x[c], 12)
        x[a] += x[b]; x[d] = rotl(x[d] xor x[a], 8)
        x[c] += x[d]; x[b] = rotl(x[b] xor x[c], 7)
    }

    private fun rotl(v: Int, n: Int): Int = (v shl n) or (v ushr (32 - n))

    private fun leWord(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xff) or
            ((bytes[offset + 1].toInt() and 0xff) shl 8) or
            ((bytes[offset + 2].toInt() and 0xff) shl 16) or
            ((bytes[offset + 3].toInt() and 0xff) shl 24)
}
