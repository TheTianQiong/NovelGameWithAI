package com.novelgame.ai.core.util

/**
 * 粗略 Token 估算，仅用于界面展示与上下文裁剪。
 * 中文约 1 字 ≈ 1 token，英文约 3.6 字符 ≈ 1 token。
 */
fun estimateTokens(text: String): Int {
    if (text.isBlank()) return 0
    var cjk = 0
    var other = 0
    for (ch in text) {
        if (ch.code in 0x4E00..0x9FFF || ch.code in 0x3000..0x30FF || ch.code in 0xFF00..0xFFEF) {
            cjk++
        } else {
            other++
        }
    }
    return cjk + (other / 3.6).toInt() + 4
}

fun estimateMessagesTokens(messages: List<String>): Int =
    messages.sumOf { estimateTokens(it) } + messages.size * 4

/** 从流式片段中尽量提取叙事字段 n，用于生成过程中的即时预览。 */
fun extractPartialNarrative(text: String): String {
    val key = Regex("\"n\"\\s*:\\s*\"")
    val m = key.find(text) ?: return ""
    val start = m.range.last + 1
    val sb = StringBuilder()
    var i = start
    while (i < text.length) {
        val ch = text[i]
        if (ch == '\\' && i + 1 < text.length) {
            val next = text[i + 1]
            sb.append(
                when (next) {
                    'n' -> '\n'
                    't' -> '\t'
                    '"' -> '"'
                    '\\' -> '\\'
                    else -> next
                }
            )
            i += 2
            continue
        }
        if (ch == '"') break
        sb.append(ch)
        i++
    }
    return sb.toString()
}

/** 从模型输出中提取 JSON 主体（容忍代码块、前后说明文字）。 */
fun extractJsonObject(text: String): String? {
    val trimmed = text.trim()
    val fence = Regex("```(?:json)?\\s*([\\s\\S]*?)```").find(trimmed)
    val candidate = fence?.groupValues?.get(1)?.trim() ?: trimmed
    val start = candidate.indexOf('{')
    if (start < 0) return null
    var depth = 0
    var inString = false
    var escape = false
    for (i in start until candidate.length) {
        val ch = candidate[i]
        if (inString) {
            when {
                escape -> escape = false
                ch == '\\' -> escape = true
                ch == '"' -> inString = false
            }
        } else {
            when (ch) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return candidate.substring(start, i + 1)
                }
            }
        }
    }
    return null
}

fun clamp(v: Int, min: Int, max: Int): Int = if (v < min) min else if (v > max) max else v

fun pct(cur: Int, max: Int): Float = if (max <= 0) 0f else (cur.toFloat() / max).coerceIn(0f, 1f)
