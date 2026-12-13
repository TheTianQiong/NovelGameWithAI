package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    /** openai | anthropic | gemini */
    val kind: String = "openai",
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val smallModel: String = "",
    val temperature: Double = 0.8,
    val maxTokens: Int = 1200,
    val jsonMode: Boolean = true,
    val stream: Boolean = true,
    val extraHeaders: Map<String, String> = emptyMap(),
) {
    val configured: Boolean get() = baseUrl.isNotBlank() && model.isNotBlank()
}

@Serializable
data class WebDavConfig(
    val url: String = "",
    val username: String = "",
    val password: String = "",
    val remoteDir: String = "Xujie",
)

@Serializable
data class S3Config(
    val endpoint: String = "",
    val region: String = "auto",
    val bucket: String = "",
    val accessKey: String = "",
    val secretKey: String = "",
    val prefix: String = "xujie",
    val pathStyle: Boolean = true,
)

@Serializable
data class UpdateSettings(
    /** GitHub owner/repo，发布 Release 作为更新源 */
    val repo: String = "TheTianQiong/NovelGameWithAI",
    /** stable | beta */
    val channel: String = "stable",
    val autoCheck: Boolean = true,
    val useAcceleration: Boolean = true,
    /** 例如 https://ghfast.top/ ，会拼在 GitHub 链接前 */
    val accelerator: String = "https://ghfast.top/",
    val lastCheckAt: Long = 0,
    val skippedTag: String = "",
)

@Serializable
data class CloudSettings(
    val mode: String = "none",
    val webdav: WebDavConfig = WebDavConfig(),
    val s3: S3Config = S3Config(),
    val autoBackup: Boolean = false,
    val lastSyncAt: Long = 0,
    val lastSyncMessage: String = "",
)

@Serializable
data class AppSettings(
    val providers: List<ProviderConfig> = defaultProviders(),
    val activeProviderId: String = "deepseek",
    val contextTurns: Int = 8,
    /** 新存档默认叙事长度；已有存档使用各自保存的值。 */
    val defaultNarrativeLength: String = NarrativeLengths.STANDARD,
    val autoSummarize: Boolean = true,
    val summarizeEvery: Int = 12,
    /** 开局用同一段固定提示词预热服务商前缀缓存。 */
    val prewarmCache: Boolean = true,
    /** stream=逐字流式；whole=完成后整段显示 */
    val outputMode: String = "stream",
    /** system | light | dark */
    val themeMode: String = "system",
    /** world | neon | jade | paper | minimal */
    val themeStyle: String = "world",
    /** sans | serif */
    val fontFamilyId: String = "sans",
    /** 基准字号；16 为原始大小 */
    val fontSize: Float = 16f,
    /** 界面整体密度缩放，1.0 为原始大小 */
    val uiScale: Float = 0.9f,
    /** vertical | horizontal —— 已读剧情的浏览方式 */
    val historyLayout: String = "vertical",
    /** 设置页进入 / 退出详情时的过渡动画 */
    val settingsAnimations: Boolean = true,
    /** 主页世界包列表是否收起 */
    val worldPacksCollapsed: Boolean = false,
    /** auto | left | right | top | bottom —— 游戏信息栏停靠位置 */
    val panelDock: String = "auto",
    val update: UpdateSettings = UpdateSettings(),
    val cloud: CloudSettings = CloudSettings(),
    val acceptedLocalOnly: Boolean = false,
    /** 已同意的使用条款版本；低于 Terms.VERSION 时启动会再次询问 */
    val acceptedTermsVersion: Int = 0,
    val showProtocolDebug: Boolean = false,
) {
    fun active(): ProviderConfig? =
        providers.firstOrNull { it.id == activeProviderId }
            ?: providers.firstOrNull { it.configured }
            ?: providers.firstOrNull()

    /**
     * 上传到用户自己云端的设置副本：保留外观、上下文与服务商公开参数，
     * 去掉 API Key、自定义鉴权头与整个云同步配置（其中含账号密码）。
     */
    fun forSync(): AppSettings = copy(
        providers = providers.map { it.copy(apiKey = "", extraHeaders = emptyMap()) },
        cloud = CloudSettings(),
    )

    /**
     * 合并云端设置：偏好以云端为准，密钥、自定义头和云同步凭据始终保留本机值。
     */
    fun mergeFromSync(remote: AppSettings): AppSettings {
        val localById = providers.associateBy { it.id }
        val mergedProviders = remote.providers.map { rp ->
            val local = localById[rp.id]
            rp.copy(
                apiKey = local?.apiKey.orEmpty(),
                extraHeaders = local?.extraHeaders.orEmpty(),
            )
        } + providers.filter { p -> remote.providers.none { it.id == p.id } }
        val active = remote.activeProviderId.takeIf { id -> mergedProviders.any { it.id == id } }
            ?: activeProviderId.takeIf { id -> mergedProviders.any { it.id == id } }
            ?: mergedProviders.firstOrNull()?.id.orEmpty()
        return remote.copy(
            providers = mergedProviders,
            activeProviderId = active,
            cloud = cloud,
            acceptedLocalOnly = acceptedLocalOnly || remote.acceptedLocalOnly,
        )
    }
}

fun defaultProviders(): List<ProviderConfig> = listOf(
    ProviderConfig(
        id = "deepseek",
        name = "DeepSeek",
        kind = "openai",
        baseUrl = "https://api.deepseek.com/v1",
        model = "deepseek-chat",
        smallModel = "deepseek-chat",
    ),
    ProviderConfig(
        id = "moonshot",
        name = "Moonshot Kimi",
        baseUrl = "https://api.moonshot.cn/v1",
        model = "moonshot-v1-8k",
    ),
    ProviderConfig(
        id = "zhipu",
        name = "智谱 GLM",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        model = "glm-4-flash",
    ),
    ProviderConfig(
        id = "siliconflow",
        name = "硅基流动",
        baseUrl = "https://api.siliconflow.cn/v1",
        model = "deepseek-ai/DeepSeek-V3",
    ),
    ProviderConfig(
        id = "openrouter",
        name = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        model = "deepseek/deepseek-chat",
    ),
    ProviderConfig(
        id = "openai",
        name = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        model = "gpt-4o-mini",
    ),
    ProviderConfig(
        id = "ollama",
        name = "Ollama（本地）",
        baseUrl = "http://localhost:11434/v1",
        model = "qwen2.5:7b",
    ),
    ProviderConfig(
        id = "lmstudio",
        name = "LM Studio（本地）",
        baseUrl = "http://localhost:1234/v1",
        model = "local-model",
    ),
    ProviderConfig(
        id = "anthropic",
        name = "Anthropic Claude",
        kind = "anthropic",
        baseUrl = "https://api.anthropic.com",
        model = "claude-sonnet-5-5",
        maxTokens = 1500,
        jsonMode = false,
    ),
    ProviderConfig(
        id = "gemini",
        name = "Google Gemini",
        kind = "gemini",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta",
        model = "gemini-2.5-flash",
        jsonMode = true,
    ),
)
