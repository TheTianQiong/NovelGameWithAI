package com.novelgame.ai.core.util

import kotlin.random.Random

fun newId(prefix: String): String {
    val t = nowMillis().toString(36)
    val r = Random.nextInt(0x1000, 0xffff).toString(16)
    return "$prefix$t$r"
}

fun cleanFileName(raw: String): String {
    val s = raw.trim().replace(Regex("[\\\\/:*?\"<>|\\s]+"), "-")
    return s.take(60).ifBlank { "untitled" }
}
