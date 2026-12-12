package com.novelgame.ai.core.util

@JsFun("() => Date.now()")
external fun jsNow(): Double

actual fun nowMillis(): Long = jsNow().toLong()
