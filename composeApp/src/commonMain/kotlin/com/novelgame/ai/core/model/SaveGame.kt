package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable

@Serializable
data class GameTurn(
    val id: Int,
    val player: String,
    val response: TurnResponse? = null,
    val raw: String = "",
    val ts: Long = 0,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val cachedTokens: Int? = null,
    val cacheInputTokens: Int? = null,
    val logs: List<String> = emptyList(),
) {
    val totalTokens: Int get() = promptTokens + completionTokens
    val cacheRate: Int?
        get() {
            val input = cacheInputTokens ?: return null
            if (input <= 0) return null
            return (((cachedTokens ?: 0).toLong() * 100) / input).toInt().coerceIn(0, 100)
        }
}

@Serializable
data class Usage(
    val promptTokens: Long = 0,
    val completionTokens: Long = 0,
    val calls: Int = 0,
    val savedEstimate: Long = 0,
    val cachedTokens: Long = 0,
    val cacheInputTokens: Long = 0,
) {
    val totalTokens: Long get() = promptTokens + completionTokens
    val cacheRate: Int?
        get() {
            if (cacheInputTokens <= 0) return null
            return ((cachedTokens * 100) / cacheInputTokens).toInt().coerceIn(0, 100)
        }
}

@Serializable
data class SaveGame(
    val id: String,
    val packId: String,
    val packName: String = "",
    val title: String = "",
    /** 本存档固定使用的 AI 服务商；空字符串表示跟随设置中的默认服务商。 */
    val providerId: String = "",
    /** concise | standard | detailed | long —— 本存档固定的叙事长度。 */
    val narrativeLength: String = NarrativeLengths.STANDARD,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val state: GameState = GameState(),
    val turns: List<GameTurn> = emptyList(),
    val summary: String = "",
    val summarizedTurns: Int = 0,
    val memories: List<String> = emptyList(),
    val usage: Usage = Usage(),
    val ending: String? = null,
    val format: Int = 1,
)

@Serializable
data class SaveMeta(
    val id: String,
    val packId: String,
    val packName: String,
    val title: String,
    val updatedAt: Long,
    val turnCount: Int,
    val finished: Boolean,
    val providerId: String = "",
    val narrativeLength: String = NarrativeLengths.STANDARD,
    val totalTokens: Long = 0,
    val cachedTokens: Long = 0,
    val cacheInputTokens: Long = 0,
)
