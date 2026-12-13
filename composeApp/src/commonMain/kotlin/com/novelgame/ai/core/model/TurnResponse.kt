package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable

@Serializable
data class GameOption(
    val kind: String = "safe",
    val text: String = "",
    val prompt: String? = null,
)

/**
 * AI 每回合返回的紧凑结构。字段使用单字母键以进一步压缩 Token：
 * t=时间 s=地点 n=叙事 o=选项 d=数值变化 i=物品 r=好感 c=状态 p=面板 x=附加情报 m=记忆 f=标记 g=主线 e=结局
 */
@Serializable
data class QuestUpdate(
    val id: String,
    val title: String = "",
    /** active | done | failed */
    val status: String = "active",
    val objective: String = "",
    val note: String = "",
)

@Serializable
data class NpcUpdate(
    val id: String,
    val location: String = "",
    val attitude: String = "",
    val note: String = "",
    val alive: Boolean? = null,
)

@Serializable
data class TurnResponse(
    val time: String? = null,
    val scene: String? = null,
    val narr: String = "",
    val options: List<GameOption> = emptyList(),
    val deltas: Map<String, Int> = emptyMap(),
    val items: List<String> = emptyList(),
    val relations: Map<String, Int> = emptyMap(),
    val conditions: List<String> = emptyList(),
    val panel: String = "normal",
    val info: List<String> = emptyList(),
    val memory: String? = null,
    val flags: Map<String, String> = emptyMap(),
    val goal: String? = null,
    val ending: String? = null,
    val raw: String = "",
    val quests: List<QuestUpdate> = emptyList(),
    val npcs: List<NpcUpdate> = emptyList(),
    /** 本回合解锁 / 到达的地点 id 或名称，用于地图迷雾。 */
    val places: List<String> = emptyList(),
    /** 本地渲染的图表数据（可选）。 */
    val charts: List<TurnChart> = emptyList(),
)
