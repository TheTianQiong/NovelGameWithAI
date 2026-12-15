package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * 世界包（World Pack）：平台的可扩展核心。
 *
 * 一个世界包 = 世界观规则 + 数值定义 + 创角素材 + NPC + 地点 + 关键词设定 + 快捷指令。
 * 客户端只认这些通用字段，因此同一套引擎可以适配赛博、修仙、克苏鲁、宫斗等题材。
 */
@Serializable
data class WorldPack(
    val schema: Int = 1,
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val author: String = "佚名",
    val version: String = "1.0",
    val genre: String = "",
    val tagline: String = "",
    val theme: WorldTheme = WorldTheme(),
    /** 硬性叙事规则，会原样进入系统提示词。请保持精炼，重复内容会消耗 Token。 */
    val rules: List<String> = emptyList(),
    val opening: Opening? = null,
    val openingScenes: List<String> = emptyList(),
    val creation: Creation = Creation(),
    val stats: List<StatDef> = emptyList(),
    val attributes: List<AttrDef> = emptyList(),
    val resources: List<ResourceDef> = emptyList(),
    val conditions: List<String> = emptyList(),
    val commands: List<QuickAction> = emptyList(),
    val npcs: List<NpcDef> = emptyList(),
    val places: List<PlaceDef> = emptyList(),
    val lore: List<LoreEntry> = emptyList(),
    val endings: List<String> = emptyList(),
    val startingItems: List<String> = emptyList(),
    val statusHint: String = "",
    /** 可选主线参考；AI 按每条主线的偏离度尽量贴近主线推进。 */
    val mainlines: List<MainlineDef> = emptyList(),
    /** 未单独设置偏离度的主线默认值 0~100。 */
    val mainlineDeviation: Int = 30,
    /** 支线 / 自由探索偏离度 0~100；越大越允许复杂支线与分支。 */
    val sublineDeviation: Int = 40,
    /** 加密导入的包只读；不参与序列化，也不会写回明文。 */
    @Transient val sealed: Boolean = false,
) {
    fun stat(key: String): StatDef? = stats.firstOrNull { it.key == key }
    fun attr(key: String): AttrDef? = attributes.firstOrNull { it.key == key }
    fun resource(key: String): ResourceDef? = resources.firstOrNull { it.key == key }
    fun npc(key: String): NpcDef? = npcs.firstOrNull { it.id == key || it.name == key }
    fun allKeys(): Set<String> = buildSet {
        stats.forEach { add(it.key) }
        attributes.forEach { add(it.key) }
        resources.forEach { add(it.key) }
        add("level"); add("exp")
    }
}

@Serializable
data class WorldTheme(
    val bg: String = "#0B0E13",
    val panel: String = "#0F151E",
    val panelAlt: String = "#0D1117",
    val accent: String = "#4A7C8E",
    val accentBright: String = "#7FE0D4",
    val text: String = "#C8D6DC",
    val muted: String = "#7A8A92",
    val border: String = "#243444",
    val danger: String = "#C05F55",
    val gold: String = "#C9A45C",
    val pink: String = "#D88FA5",
    val purple: String = "#8B6FA8",
    val green: String = "#8FBFA0",
    val blue: String = "#7FA8C9",
)

@Serializable
data class StatDef(
    val key: String,
    val label: String,
    val start: Int = 100,
    val max: Int = 100,
    val color: String = "#C05F55",
    val bar: Boolean = true,
    /** 归零即死亡 / 崩溃 */
    val fatalAtZero: Boolean = false,
    /** 数值越高越危险（例如神经负荷） */
    val highIsBad: Boolean = false,
    val unit: String = "",
)

@Serializable
data class AttrDef(
    val key: String,
    val label: String,
    val start: Int = 1,
    val max: Int = 20,
)

@Serializable
data class ResourceDef(
    val key: String,
    val label: String,
    val start: Int = 0,
    val color: String = "#C9A45C",
    val allowNegative: Boolean = false,
    val min: Int = 0,
    val max: Int = 999999,
)

@Serializable
data class Opening(
    val time: String = "",
    val scene: String = "",
    val narr: String = "",
    val options: List<OptionDef> = emptyList(),
    val prompt: String = "",
)

@Serializable
data class OptionDef(
    val kind: String = "safe",
    val text: String,
    val prompt: String? = null,
)

@Serializable
data class QuickAction(
    val label: String,
    /** local:status / local:inventory / local:relations / local:map / local:saves / local:help / local:settings */
    val action: String,
    /** 是否在自由输入框中预填（AI 类指令） */
    val prefill: String = "",
)

@Serializable
data class Creation(
    val genders: List<String> = listOf("男", "女", "义体无性别", "自定义"),
    val ageMin: Int = 16,
    val ageMax: Int = 60,
    val ageDefault: Int = 24,
    val statBudget: Int = 60,
    val statMin: Int = 1,
    val statMax: Int = 15,
    val talentPoints: Int = 5,
    val origins: List<Origin> = emptyList(),
    val paths: List<PathDef> = emptyList(),
    val talents: List<Talent> = emptyList(),
    val freeBackground: Boolean = true,
    val budgetHint: String = "",
)

@Serializable
data class Origin(
    val id: String,
    val name: String,
    val desc: String = "",
    val mods: Map<String, Int> = emptyMap(),
    val items: List<String> = emptyList(),
)

@Serializable
data class PathDef(
    val id: String,
    val name: String,
    val desc: String = "",
    val goal: String = "",
)

@Serializable
data class Talent(
    val id: String,
    val name: String,
    val desc: String = "",
    val cost: Int = 1,
    val mods: Map<String, Int> = emptyMap(),
)

@Serializable
data class NpcDef(
    val id: String,
    val name: String,
    val role: String = "",
    val desc: String = "",
    val likes: String = "",
    val startFavor: Int = 0,
    val faction: String = "",
    /** 性格关键词与行为底线。 */
    val personality: String = "",
    /** 背景故事，供 AI 保持角色一致性。 */
    val background: String = "",
    /** 主要配角个人故事线的关键节点，可分段。 */
    val storyline: String = "",
    /** 角色故事线偏离度 0~100：0 严格按设定，100 可自由改写。 */
    val deviation: Int = 40,
)

@Serializable
data class MainlineDef(
    val id: String,
    val title: String,
    /** 这条主线的整体走向与玩家目标。 */
    val summary: String = "",
    /** 可选关键阶段 / 节点，按顺序推进。 */
    val stages: List<String> = emptyList(),
    /** 偏离度 0~100：0 严格按主线，100 允许大幅改写；-1 表示使用世界包 mainlineDeviation。 */
    val deviation: Int = -1,
    val note: String = "",
)

@Serializable
data class PlaceDef(
    val id: String,
    val name: String,
    val level: String = "",
    val desc: String = "",
    val danger: Int = 0,
)

@Serializable
data class LoreEntry(
    /** 命中这些关键词时，该条设定才会被注入上下文，避免每回合重复发送整本设定。 */
    val keys: List<String> = emptyList(),
    val text: String = "",
)

@Serializable
data class PackValidation(
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
) {
    val ok: Boolean get() = errors.isEmpty()
}

fun WorldPack.validate(): PackValidation {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()
    if (id.isBlank()) errors += "缺少 id"
    if (name.isBlank()) errors += "缺少名称"
    if (stats.isEmpty()) warnings += "未定义生命/能量等状态数值"
    if (attributes.isEmpty()) warnings += "未定义属性"
    if (creation.origins.isEmpty()) warnings += "未定义出身"
    if (opening == null) warnings += "未定义开场，开局时将调用 AI 生成"
    if (rules.isEmpty()) warnings += "未配置叙事规则，AI 行为可能不稳定"
    val dupStats = stats.groupBy { it.key }.filter { it.value.size > 1 }.keys
    if (dupStats.isNotEmpty()) errors += "状态 key 重复: ${dupStats.joinToString()}"
    val all = stats.map { it.key } + attributes.map { it.key } + resources.map { it.key }
    val dup = all.groupBy { it }.filter { it.value.size > 1 }.keys
    if (dup.isNotEmpty()) errors += "数值 key 重复: ${dup.joinToString()}"
    if (mainlines.any { it.title.isBlank() }) warnings += "存在缺少标题的主线"
    if (mainlines.any { it.id.isBlank() }) warnings += "存在缺少 id 的主线"
    if (mainlines.any { it.deviation !in -1..100 }) warnings += "主线偏离度应在 0~100 之间"
    if (npcs.any { it.deviation !in 0..100 }) warnings += "NPC 偏离度应在 0~100 之间"
    return PackValidation(errors, warnings)
}

@Serializable
data class SyncManifest(
    val app: String = "xujie",
    val version: Int = 1,
    val updatedAt: Long = 0,
    val saves: List<SaveRef> = emptyList(),
    val packs: List<SaveRef> = emptyList(),
    /** >0 表示云端包含不含密钥的用户设置。 */
    val settingsUpdatedAt: Long = 0,
)

@Serializable
data class SaveRef(
    val id: String,
    val title: String = "",
    val updatedAt: Long = 0,
)

@Serializable
data class ExportBundle(
    val app: String = "xujie",
    val version: Int = 1,
    val exportedAt: Long = 0,
    val settings: AppSettings? = null,
    val packs: List<WorldPack> = emptyList(),
    /** 加密世界包的原始封装字符串，整包备份时保持密文。 */
    val sealedPacks: List<String> = emptyList(),
    val saves: List<SaveGame> = emptyList(),
)
