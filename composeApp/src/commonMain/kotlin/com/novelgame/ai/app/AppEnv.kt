package com.novelgame.ai.app

import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.storage.LocalStore

/**
 * 平台注入的运行环境：三端各自构造，common 代码不关心具体实现。
 */
class AppEnv(
    val store: LocalStore,
    val http: HttpTransport,
    val platformName: String,
    val dataDir: String,
    val systemInfo: String = "",
)
