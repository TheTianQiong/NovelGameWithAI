package com.novelgame.ai.core.sync

interface RemoteStore {
    suspend fun test(): String
    suspend fun put(path: String, content: String)
    suspend fun get(path: String): String?
    suspend fun delete(path: String)
}

fun encodePathSegment(raw: String): String {
    val bytes = raw.encodeToByteArray()
    val sb = StringBuilder()
    for (b in bytes) {
        val v = b.toInt() and 0xff
        val ch = v.toChar()
        if (ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
            sb.append(ch)
        } else {
            sb.append('%')
            sb.append("0123456789ABCDEF"[v ushr 4])
            sb.append("0123456789ABCDEF"[v and 0x0f])
        }
    }
    return sb.toString()
}

fun encodePath(path: String): String =
    path.split('/').filter { it.isNotEmpty() }.joinToString("/") { encodePathSegment(it) }

fun joinUrl(base: String, path: String): String =
    base.trimEnd('/') + "/" + encodePath(path)
