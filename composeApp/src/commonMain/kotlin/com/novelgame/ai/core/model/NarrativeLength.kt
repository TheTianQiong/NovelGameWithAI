package com.novelgame.ai.core.model

/**
 * 单回合叙事长度。写入存档，改变时系统提示词会变化，前缀缓存需要重新建立。
 */
data class NarrativeSpec(
    val id: String,
    val label: String,
    val hint: String,
    val sentences: String,
    val maxChars: Int,
)

object NarrativeLengths {

    const val CONCISE = "concise"
    const val STANDARD = "standard"
    const val DETAILED = "detailed"
    const val LONG = "long"

    val all: List<NarrativeSpec> = listOf(
        NarrativeSpec(CONCISE, "精简", "节奏快，适合连续操作", "1~2", 80),
        NarrativeSpec(STANDARD, "标准", "默认，兼顾信息与省 Token", "1~3", 120),
        NarrativeSpec(DETAILED, "详细", "更多环境、动作与心理描写", "3~6", 260),
        NarrativeSpec(LONG, "长篇", "接近小说段落，Token 消耗更高", "6~10", 500),
    )

    fun of(id: String): NarrativeSpec =
        all.firstOrNull { it.id == id } ?: all.first { it.id == STANDARD }
}
