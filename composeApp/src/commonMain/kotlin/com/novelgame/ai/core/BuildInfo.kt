package com.novelgame.ai.core

/**
 * 版本号唯一来源：主.次.修订(YYYYMMDDNN)
 * - 修订位表示当日之前的修改 / 编译次数
 * - 括号内为构建日期 + 当日第几个构建
 * Android versionName / 桌面 packageVersion / 产物文件名应与这里保持一致。
 */
object BuildInfo {
    const val VERSION = "0.6.0"
    const val BUILD = "2026121302"
    const val DISPLAY = VERSION + "(" + BUILD + ")"
    const val VERSION_CODE = 2026121302
    const val CHANNEL = "stable"
}
