package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable

@Serializable
data class InventoryItem(
    val name: String,
    val qty: Int = 1,
    val note: String = "",
)

@Serializable
data class QuestState(
    val id: String,
    val title: String,
    /** active | done | failed */
    val status: String = "active",
    val objective: String = "",
    val note: String = "",
)

@Serializable
data class NpcState(
    val id: String,
    val name: String = "",
    val role: String = "",
    val faction: String = "",
    val location: String = "",
    val attitude: String = "",
    val note: String = "",
    val alive: Boolean = true,
    val lastSeen: String = "",
    /** 是否已在剧情中登场 / 被主角遇到。 */
    val met: Boolean = false,
    val firstSeen: String = "",
    /** 玩家在「人物」页手动登记的人物。 */
    val manual: Boolean = false,
)

/**
 * 权威游戏状态。由本地引擎持有并结算，AI 每回合只返回变化量，
 * 从而避免长对话中数值漂移，也避免反复重发完整状态卡。
 */
@Serializable
data class GameState(
    val name: String = "",
    val codeName: String = "",
    val gender: String = "男",
    val age: Int = 24,
    val appearance: String = "",
    val originId: String = "",
    val pathId: String = "",
    val talentIds: List<String> = emptyList(),
    val values: Map<String, Int> = emptyMap(),
    val maxMods: Map<String, Int> = emptyMap(),
    val conditions: List<String> = emptyList(),
    val relations: Map<String, Int> = emptyMap(),
    val inventory: List<InventoryItem> = emptyList(),
    val flags: Map<String, String> = emptyMap(),
    val location: String = "",
    val timeLabel: String = "",
    val level: Int = 1,
    val title: String = "觉醒者",
    val exp: Int = 0,
    val goal: String = "",
    val note: String = "",
    val deathReason: String? = null,
    val quests: List<QuestState> = emptyList(),
    val npcs: Map<String, NpcState> = emptyMap(),
    val unlockedPlaces: List<String> = emptyList(),
    /** 本地自动记录的关键事件，保证跨摘要后剧情与人际关系不丢线。 */
    val timeline: List<String> = emptyList(),
) {
    fun value(key: String): Int = if (key == "level") level else if (key == "exp") exp else values[key] ?: 0
}

data class CharacterSetup(
    val name: String,
    val codeName: String,
    val gender: String,
    val age: Int,
    val appearance: String,
    val originId: String,
    val pathId: String,
    val talentIds: List<String>,
    val attrs: Map<String, Int>,
    val note: String = "",
)
