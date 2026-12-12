package com.novelgame.ai

import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.model.CloudSettings
import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.model.WebDavConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsSyncTest {
    private val local = AppSettings(
        providers = listOf(
            ProviderConfig(
                id = "p1",
                name = "My API",
                baseUrl = "https://api.example.com/v1",
                apiKey = "sk-local-secret",
                model = "model-a",
                extraHeaders = mapOf("Authorization" to "Bearer secret"),
            )
        ),
        activeProviderId = "p1",
        themeStyle = "world",
        fontSize = 16f,
        uiScale = 0.9f,
        historyLayout = "vertical",
        cloud = CloudSettings(
            mode = "webdav",
            webdav = WebDavConfig(url = "https://dav.example.com", username = "u", password = "p"),
        ),
    )

    @Test
    fun syncCopyStripsSecrets() {
        val copy = local.forSync()
        assertEquals("", copy.providers.single().apiKey)
        assertTrue(copy.providers.single().extraHeaders.isEmpty())
        assertEquals("none", copy.cloud.mode)
        assertEquals("", copy.cloud.webdav.password)
        assertEquals("My API", copy.providers.single().name)
        assertEquals("https://api.example.com/v1", copy.providers.single().baseUrl)
    }

    @Test
    fun restoreKeepsLocalSecretsAndCloud() {
        val remote = local.forSync().copy(
            themeStyle = "paper",
            fontSize = 20f,
            uiScale = 0.8f,
            historyLayout = "horizontal",
        )
        val merged = local.mergeFromSync(remote)
        assertEquals("sk-local-secret", merged.providers.single().apiKey)
        assertEquals("Bearer secret", merged.providers.single().extraHeaders["Authorization"])
        assertEquals("webdav", merged.cloud.mode)
        assertEquals("p", merged.cloud.webdav.password)
        assertEquals("paper", merged.themeStyle)
        assertEquals(20f, merged.fontSize)
        assertEquals("horizontal", merged.historyLayout)
    }
}
