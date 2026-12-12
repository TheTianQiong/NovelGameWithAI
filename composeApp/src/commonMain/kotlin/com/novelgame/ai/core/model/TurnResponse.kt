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
)
