plugins {
    kotlin("multiplatform") version "2.1.21" apply false
    kotlin("plugin.serialization") version "2.1.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.21" apply false
    id("org.jetbrains.compose") version "1.8.2" apply false
    id("com.android.application") version "8.11.1" apply false
}

// 国内网络下 GitHub Releases 常被阻断：为 Kotlin/Wasm 的 Binaryen 下载走加速镜像。
// 该扩展由 Kotlin 插件在配置 wasm 目标时创建；用反射设置以兼容插件内部 API 变化。
gradle.projectsEvaluated {
    val ext = rootProject.extensions.findByName("kotlinBinaryen") ?: return@projectsEvaluated
    runCatching {
        ext.javaClass.methods.firstOrNull { it.name == "setDownloadBaseUrl" }
            ?.invoke(ext, "https://ghfast.top/https://github.com/WebAssembly/binaryen/releases/download")
    }
}
