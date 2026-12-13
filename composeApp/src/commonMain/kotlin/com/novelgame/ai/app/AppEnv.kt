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
    /** 用系统浏览器 / 外部应用打开教程与帮助链接。 */
    val openUrl: (String) -> Unit = {},
    /**
     * 应用内下载更新并交给平台安装。
     * 返回给用户看的结果说明；失败时抛异常。Web 只能触发下载，无法自动替换。
     */
    val installUpdate: (suspend (url: String, fileName: String, onProgress: (Float) -> Unit) -> String)? = null,
    /** 拒绝使用条款时退出应用。 */
    val exitApp: () -> Unit = {},
)
