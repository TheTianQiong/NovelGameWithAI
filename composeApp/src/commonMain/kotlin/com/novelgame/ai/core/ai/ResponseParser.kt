package com.novelgame.ai.core.ai

import com.novelgame.ai.core.model.ChartSeries
import com.novelgame.ai.core.model.GameOption
import com.novelgame.ai.core.model.NpcUpdate
import com.novelgame.ai.core.model.TurnChart
import com.novelgame.ai.core.model.QuestUpdate
import com.novelgame.ai.core.model.TurnResponse
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.extractJsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 将模型输出解析为回合结构。故意做得宽松：
 * - 允许 JSON 外层有 ```json 或解释文字
 * - 允许紧凑键（t/s/n/o/d...）与完整键混用
 * - 解析失败时退化为纯叙事，保证游戏不中断
 */
object ResponseParser {

    private val kinds = setOf("safe", "risk", "chance", "relation", "market", "combat", "hack", "explore", "story")

    fun parse(raw: String, pack: WorldPack? = null): TurnResponse {
        val jsonText = extractJsonObject(raw)
        if (jsonText == null) return fallback(raw)

        return runCatching {
            val obj = AppJson.parseToJsonElement(jsonText).jsonObject
            val aliases = buildAliases(pack)
            val narr = obj.str("n", "narr", "narrative", "text", "story") ?: ""
            val options = obj.opt("o", "options").toOptions()
            val deltas = obj.opt("d", "delta", "deltas", "state").toIntMap(aliases)
            val relations = obj.opt("r", "relations", "favor").toIntMap(emptyMap())
            val conditions = obj.opt("c", "conditions", "status").toStringList()
            val items = obj.opt("i", "items", "inventory").toStringList()
            val info = obj.opt("x", "info", "hint", "hints").toStringList()
            val flags = obj.opt("f", "flags").toStringMap()
            val quests = obj.opt("q", "quests").toQuestUpdates()
            val npcs = obj.opt("k", "npcs", "npc").toNpcUpdates()
            val places = obj.opt("z", "places", "unlock").toStringList()
                .map { it.removePrefix("+").trim() }
                .filter { it.isNotBlank() }
            val charts = obj.opt("h", "charts", "chart").toCharts()
            val ending = obj.str("e", "ending", "end")
            val panel = (obj.str("p", "panel") ?: "normal").lowercase().let {
                if (it in setOf("normal", "combat", "hack", "market", "relation", "explore", "ending")) it else "normal"
            }

            TurnResponse(
                time = obj.str("t", "time"),
                scene = obj.str("s", "scene", "place"),
                narr = narr.ifBlank { fallback(raw).narr },
                options = if (options.isEmpty()) defaultOptions() else options,
                deltas = deltas,
                items = items,
                relations = relations,
                conditions = conditions,
                panel = panel,
                info = info.take(6),
                memory = obj.str("m", "memory", "memo"),
                flags = flags,
                goal = obj.str("g", "goal", "main"),
                ending = ending,
                raw = raw.trim(),
                quests = quests,
                npcs = npcs,
                places = places,
                charts = charts,
            )
        }.getOrElse { fallback(raw) }
    }

    fun fallback(raw: String): TurnResponse {
        val cleaned = raw
            .replace(Regex("^```[a-zA-Z]*\\s*"), "")
            .replace(Regex("\\s*```$"), "")
            .trim()
        return TurnResponse(
            narr = cleaned.ifBlank { "（模型没有返回可读内容，请重试或检查 API 配置。）" },
            options = defaultOptions(),
            raw = raw.trim(),
            panel = "normal",
        )
    }

    private fun defaultOptions(): List<GameOption> = listOf(
        GameOption("safe", "继续"),
        GameOption("story", "观察周围"),
    )

    private fun buildAliases(pack: WorldPack?): Map<String, String> {
        val m = mutableMapOf<String, String>()
        m["生命"] = "hp"
        m["血量"] = "hp"
        m["能量"] = "energy"
        m["灵力"] = "energy"
        m["神经"] = "neuro"
        m["神经负荷"] = "neuro"
        m["信用点"] = "credits"
        m["信用"] = "credits"
        m["声望"] = "rep"
        m["通缉度"] = "heat"
        m["通缉"] = "heat"
        m["等级"] = "level"
        m["经验"] = "exp"
        pack?.stats?.forEach { m[it.label] = it.key }
        pack?.attributes?.forEach { m[it.label] = it.key }
        pack?.resources?.forEach { m[it.label] = it.key }
        return m
    }

    private fun JsonObject.opt(vararg keys: String): JsonElement? {
        for (k in keys) {
            this[k]?.let { return it }
        }
        return null
    }

    private fun JsonObject.str(vararg keys: String): String? {
        val e = opt(*keys) ?: return null
        return when (e) {
            is JsonPrimitive -> e.contentOrNull?.takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun JsonElement?.toOptions(): List<GameOption> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            when (el) {
                is JsonArray -> {
                    val kindRaw = el.getOrNull(0)?.asText() ?: "safe"
                    val text = el.getOrNull(1)?.asText() ?: return@mapNotNull null
                    if (text.isBlank()) null else GameOption(normalizeKind(kindRaw), text.take(40))
                }
                is JsonObject -> {
                    val kindRaw = el.str("k", "kind", "type", "tag") ?: "safe"
                    val text = el.str("t", "text", "label", "title") ?: return@mapNotNull null
                    val prompt = el.str("p", "prompt", "action")
                    if (text.isBlank()) null else GameOption(normalizeKind(kindRaw), text.take(40), prompt)
                }
                is JsonPrimitive -> {
                    val text = el.contentOrNull ?: return@mapNotNull null
                    if (text.isBlank()) null else GameOption("safe", text.take(40))
                }
                else -> null
            }
        }.take(6)
    }

    private fun normalizeKind(raw: String): String {
        val r = raw.trim().lowercase()
        val map = mapOf(
            "安全" to "safe", "稳妥" to "safe",
            "风险" to "risk", "危险" to "risk",
            "机遇" to "chance", "奇遇" to "chance",
            "关系" to "relation", "感情" to "relation",
            "黑市" to "market", "交易" to "market",
            "战斗" to "combat", "冲突" to "combat",
            "黑客" to "hack", "入侵" to "hack",
            "探索" to "explore", "调查" to "explore",
            "剧情" to "story", "继续" to "story",
        )
        val k = map[r] ?: r
        return if (k in kinds) k else "safe"
    }

    private fun JsonElement?.toIntMap(aliases: Map<String, String>): Map<String, Int> {
        val obj = this as? JsonObject ?: return emptyMap()
        val out = mutableMapOf<String, Int>()
        for ((rawKey, v) in obj) {
            val key = aliases[rawKey] ?: rawKey
            val n = v.asInt() ?: continue
            out[key] = n
        }
        return out
    }

    private fun JsonElement?.toStringList(): List<String> {
        return when (this) {
            is JsonArray -> mapNotNull { it.asText()?.takeIf(String::isNotBlank) }
            is JsonPrimitive -> contentOrNull?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
            else -> emptyList()
        }
    }

    private fun JsonElement?.toStringMap(): Map<String, String> {
        val obj = this as? JsonObject ?: return emptyMap()
        return obj.mapNotNull { (k, v) -> v.asText()?.let { k to it } }.toMap()
    }

    private fun JsonElement?.toQuestUpdates(): List<QuestUpdate> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            when (el) {
                is JsonArray -> {
                    val first = el.getOrNull(0)?.asText()?.trim() ?: return@mapNotNull null
                    if (first.startsWith("-")) {
                        val id = first.removePrefix("-").trim()
                        if (id.isBlank()) null else QuestUpdate(id, status = "done")
                    } else {
                        QuestUpdate(
                            id = first,
                            title = el.getOrNull(1)?.asText().orEmpty().take(40),
                            status = normalizeQuestStatus(el.getOrNull(2)?.asText().orEmpty()),
                            objective = el.getOrNull(3)?.asText().orEmpty().take(80),
                            note = el.getOrNull(4)?.asText().orEmpty().take(80),
                        )
                    }
                }
                is JsonObject -> {
                    val id = el.str("id", "i") ?: return@mapNotNull null
                    QuestUpdate(
                        id = id,
                        title = el.str("t", "title", "name").orEmpty().take(40),
                        status = normalizeQuestStatus(el.str("s", "status", "state").orEmpty()),
                        objective = el.str("o", "objective", "goal").orEmpty().take(80),
                        note = el.str("n", "note").orEmpty().take(80),
                    )
                }
                else -> null
            }
        }.take(12)
    }

    private fun JsonElement?.toNpcUpdates(): List<NpcUpdate> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            when (el) {
                is JsonArray -> {
                    val id = el.getOrNull(0)?.asText()?.trim() ?: return@mapNotNull null
                    if (id.isBlank()) return@mapNotNull null
                    val state = el.getOrNull(4)?.asText().orEmpty()
                    NpcUpdate(
                        id = id,
                        location = el.getOrNull(1)?.asText().orEmpty().take(40),
                        attitude = el.getOrNull(2)?.asText().orEmpty().take(40),
                        note = el.getOrNull(3)?.asText().orEmpty().take(80),
                        alive = if (state.isBlank()) null else !(state.contains("死") || state.equals("dead", true)),
                    )
                }
                is JsonObject -> {
                    val id = el.str("id", "i", "n") ?: return@mapNotNull null
                    val state = el.str("state", "s").orEmpty()
                    NpcUpdate(
                        id = id,
                        location = el.str("l", "loc", "location").orEmpty().take(40),
                        attitude = el.str("a", "attitude", "mood").orEmpty().take(40),
                        note = el.str("note", "d", "desc").orEmpty().take(80),
                        alive = if (state.isBlank()) null else !(state.contains("死") || state.equals("dead", true)),
                    )
                }
                else -> null
            }
        }.take(12)
    }

    private fun normalizeQuestStatus(raw: String): String = when (raw.trim().lowercase()) {
        "done", "complete", "completed", "完成", "已完成" -> "done"
        "failed", "fail", "失败", "已失败" -> "failed"
        else -> "active"
    }

    private fun JsonElement?.toCharts(): List<TurnChart> {
        val elements = when (this) {
            is JsonObject -> listOf(this)
            is JsonArray -> toList()
            else -> emptyList()
        }
        return elements.mapNotNull { (it as? JsonObject)?.toChart() }.take(4)
    }

    private fun JsonObject.toChart(): TurnChart? {
        val kind = when (str("k", "kind", "type").orEmpty().trim().lowercase()) {
            "line", "折线", "折线图" -> "line"
            "pie", "饼图", "环形图" -> "pie"
            "progress", "进度", "进度条" -> "progress"
            else -> "bar"
        }
        val rawSeries = mutableListOf<ChartSeries>()
        when (val s = opt("s", "series", "data")) {
            is JsonArray -> {
                s.forEach { item ->
                    when (item) {
                        is JsonObject -> {
                            val name = item.str("n", "name", "label").orEmpty()
                            val values = item.opt("v", "values", "data")?.toDoubleList().orEmpty()
                            if (values.isNotEmpty()) rawSeries += ChartSeries(name, values)
                        }
                        is JsonArray -> {
                            val name = item.getOrNull(0)?.asText().orEmpty()
                            val values = item.getOrNull(1)?.toDoubleList().orEmpty()
                            if (values.isNotEmpty()) rawSeries += ChartSeries(name, values)
                        }
                        else -> Unit
                    }
                }
            }
            is JsonObject -> {
                s.forEach { (name, values) ->
                    val list = values.toDoubleList()
                    if (list.isNotEmpty()) rawSeries += ChartSeries(name, list)
                }
            }
            is JsonPrimitive -> {
                val list = s.contentOrNull?.toDoubleOrNull()?.let { listOf(it) }.orEmpty()
                if (list.isNotEmpty()) rawSeries += ChartSeries("", list)
            }
            else -> Unit
        }
        if (rawSeries.isEmpty()) return null

        var categories = opt("x", "categories", "labels").toStringList().map { it.take(16) }.take(12)
        val maxLen = maxOf(categories.size, rawSeries.maxOfOrNull { it.values.size } ?: 0).coerceAtLeast(1)
        if (categories.isEmpty()) {
            categories = (1..maxLen).map { it.toString() }
        } else if (categories.size < maxLen) {
            categories = categories + List(maxLen - categories.size) { "" }
        }
        categories = categories.take(12)
        val series = rawSeries.take(3).map { s ->
            ChartSeries(
                name = s.name.take(20),
                values = List(categories.size) { i -> (s.values.getOrNull(i) ?: 0.0).coerceAtLeast(0.0) },
            )
        }
        return TurnChart(
            kind = kind,
            title = str("t", "title").orEmpty().take(40),
            categories = categories,
            series = series,
            unit = str("u", "unit").orEmpty().take(16),
            note = str("n", "note").orEmpty().take(80),
            stacked = opt("st", "stacked")?.asBool() ?: false,
        )
    }

    private fun JsonElement?.toDoubleList(): List<Double> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.asDouble() }.take(12)
    }

    private fun JsonElement?.asBool(): Boolean? = when (this) {
        is JsonPrimitive -> when (contentOrNull?.trim()?.lowercase()) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
        else -> null
    }

    private fun JsonElement.asText(): String? = when (this) {
        is JsonPrimitive -> contentOrNull
        is JsonArray -> joinToString(" ") { it.asText() ?: "" }.trim()
        else -> null
    }

    private fun JsonElement?.asDouble(): Double? {
        val p = this as? JsonPrimitive ?: return null
        return p.doubleOrNull ?: p.contentOrNull?.toDoubleOrNull()
    }

    private fun JsonElement.asInt(): Int? {
        val p = this as? JsonPrimitive ?: return null
        val raw = p.contentOrNull?.trim() ?: return null
        return raw.removePrefix("+").toIntOrNull()
            ?: raw.toDoubleOrNull()?.toInt()
            ?: when (raw.lowercase()) {
                "true" -> 1
                "false" -> 0
                else -> null
            }
    }

    private fun JsonElement?.asTextSafe(): String? = this?.asText()
}
