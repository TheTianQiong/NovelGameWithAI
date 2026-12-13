package com.novelgame.ai

import com.novelgame.ai.core.model.UpdateSettings
import com.novelgame.ai.core.net.HttpResult
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.update.UpdateService
import com.novelgame.ai.core.update.parseVersion
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateServiceTest {
    private val releases = """
    [
      {
        "tag_name": "v0.5.0-2026121301",
        "name": "叙界 0.5.0(2026121301)",
        "body": "当前正式版",
        "html_url": "https://github.com/TheTianQiong/NovelGameWithAI/releases/tag/v0.5.0-2026121301",
        "prerelease": false,
        "draft": false,
        "assets": [
          {"name": "Xujie-0.5.0-2026121301-android-debug.apk", "browser_download_url": "https://github.com/o/r/releases/download/a/Xujie.apk"},
          {"name": "Xujie-0.5.0-2026121301-windows-x64.zip", "browser_download_url": "https://github.com/o/r/releases/download/a/Xujie-win.zip"}
        ]
      },
      {
        "tag_name": "v0.5.1-2026121302",
        "name": "叙界 0.5.1(2026121302) 测试版",
        "body": "测试版说明",
        "html_url": "https://github.com/TheTianQiong/NovelGameWithAI/releases/tag/v0.5.1-2026121302",
        "prerelease": true,
        "draft": false,
        "assets": [
          {"name": "Xujie-0.5.1-2026121302-android-debug.apk", "browser_download_url": "https://github.com/o/r/releases/download/b/Xujie.apk"}
        ]
      }
    ]
    """.trimIndent()

    private val http = object : HttpTransport {
        override suspend fun request(
            method: String,
            url: String,
            headers: Map<String, String>,
            body: String?,
            onChunk: ((String) -> Unit)?,
        ): HttpResult = HttpResult(200, releases)
    }

    @Test
    fun stableChannelIgnoresPrerelease() = runBlocking {
        val result = UpdateService(http).check(UpdateSettings(), "Android")
        assertTrue(result.ok, result.message)
        assertFalse(result.newer, "当前版本与稳定版相同，不应提示更新")
        assertEquals("v0.5.0-2026121301", result.info?.tag)
    }

    @Test
    fun betaChannelFindsNewerBuildAndAcceleratesDownload() = runBlocking {
        val cfg = UpdateSettings(
            channel = "beta",
            useAcceleration = true,
            accelerator = "https://ghfast.top/",
        )
        val result = UpdateService(http).check(cfg, "Android")
        assertTrue(result.ok, result.message)
        assertTrue(result.newer)
        assertEquals("v0.5.1-2026121302", result.info?.tag)
        assertTrue(result.info?.downloadUrl?.startsWith("https://ghfast.top/https://github.com/") == true)
    }

    @Test
    fun parsesDisplayAndTagVersions() {
        val tag = parseVersion("v0.5.0-2026121301")
        val display = parseVersion("0.5.0(2026121301)")
        assertEquals(tag, display)
        assertTrue(parseVersion("v0.5.1-2026121302")!! > tag!!)
    }
}
