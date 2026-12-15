package com.novelgame.ai.core.engine

import com.novelgame.ai.core.model.CharacterSetup
import com.novelgame.ai.core.model.GameState
import com.novelgame.ai.core.model.InventoryItem
import com.novelgame.ai.core.model.NpcState
import com.novelgame.ai.core.model.QuestState
import com.novelgame.ai.core.model.TurnResponse
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.clamp

data class ApplyResult(
    val state: GameState,
    val logs: List<String>,
    val ending: String? = null,
    val death: Boolean = false,
)

/**
 * 本地数值引擎：AI 只给变化量，这里负责所有夹取、死亡判定与状态一致性。
 */
object GameEngine {

    fun createState(pack: WorldPack, setup: CharacterSetup): GameState {
        val values = mutableMapOf<String, Int>()
        pack.stats.forEach { values[it.key] = it.start }
        pack.attributes.forEach { values[it.key] = it.start }
        pack.resources.forEach { values[it.key] = it.start }
        setup.attrs.forEach { (k, v) -> if (pack.attr(k) != null) values[k] = v }

        val maxMods = mutableMapOf<String, Int>()
        val origin = pack.creation.origins.firstOrNull { it.id == setup.originId }
        val talents = pack.creation.talents.filter { it.id in setup.talentIds }

        fun applyMods(mods: Map<String, Int>) {
            for ((k, v) in mods) {
                if (k.startsWith("max.")) {
                    val target = k.removePrefix("max.")
                    maxMods[target] = (maxMods[target] ?: 0) + v
                } else {
                    values[k] = (values[k] ?: 0) + v
                }
            }
        }
        origin?.mods?.let(::applyMods)
        talents.forEach { applyMods(it.mods) }

        pack.stats.forEach { def ->
            val max = def.max + (maxMods[def.key] ?: 0)
            values[def.key] = clamp(values[def.key] ?: def.start, 0, max)
        }
        pack.attributes.forEach { def ->
            values[def.key] = clamp(values[def.key] ?: def.start, 1, def.max)
        }
        pack.resources.forEach { def ->
            val v = values[def.key] ?: def.start
            values[def.key] = clamp(v, if (def.allowNegative) minOf(0, def.min) else def.min, def.max)
        }

        val items = mutableListOf<InventoryItem>()
        pack.startingItems.forEach { raw ->
            val (name, qty) = parseItemSpec(raw)
            if (name.isNotBlank()) addItem(items, name, qty)
        }
        origin?.items?.forEach { raw ->
            val (name, qty) = parseItemSpec(raw)
            if (name.isNotBlank()) addItem(items, name, qty)
        }

        val relations = pack.npcs.filter { it.startFavor != 0 }.associate { it.id to it.startFavor }
        val path = pack.creation.paths.firstOrNull { it.id == setup.pathId }
        val openingText = buildString {
            pack.opening?.scene?.let { append(it).append(' ') }
            pack.opening?.narr?.let { append(it).append(' ') }
            pack.opening?.prompt?.let { append(it).append(' ') }
            pack.opening?.options?.forEach { append(it.text).append(' ') }
        }
        val npcs = pack.npcs.associate { npc ->
            val met = npc.name.isNotBlank() && openingText.contains(npc.name)
            npc.id to NpcState(
                id = npc.id,
                name = npc.name,
                role = npc.role,
                faction = npc.faction,
                met = met,
                firstSeen = if (met) pack.opening?.time.orEmpty() else "",
                lastSeen = if (met) pack.opening?.scene.orEmpty() else "",
            )
        }
        val openingScene = pack.opening?.scene.orEmpty()
        val unlocked = pack.places
            .filter { openingScene.contains(it.name) || openingScene.contains(it.id) }
            .map { it.id }
            .ifEmpty { if (openingScene.isBlank()) pack.places.take(1).map { it.id } else emptyList() }
        val quests = if (path?.goal.isNullOrBlank()) {
            emptyList()
        } else {
            listOf(QuestState(id = "main", title = path.goal, status = "active", objective = path.goal))
        }

        return GameState(
            name = setup.name.trim(),
            codeName = setup.codeName.trim().ifBlank { setup.name.trim().take(4) },
            gender = setup.gender,
            age = setup.age,
            appearance = setup.appearance,
            originId = setup.originId,
            pathId = setup.pathId,
            talentIds = setup.talentIds,
            values = values,
            maxMods = maxMods,
            relations = relations,
            inventory = items,
            location = pack.opening?.scene.orEmpty(),
            timeLabel = pack.opening?.time.orEmpty(),
            goal = path?.goal.orEmpty(),
            note = setup.note,
            title = path?.name ?: "初入此界",
            quests = quests,
            npcs = npcs,
            unlockedPlaces = unlocked,
        )
    }

    fun apply(pack: WorldPack, state: GameState, resp: TurnResponse): ApplyResult {
        val logs = mutableListOf<String>()
        val values = state.values.toMutableMap()
        var level = state.level
        var exp = state.exp

        for ((rawKey, delta) in resp.deltas) {
            if (delta == 0) continue
            when (rawKey) {
                "level" -> {
                    val newLevel = (level + delta).coerceAtLeast(1)
                    if (newLevel != level) logs += "等级 ${if (delta > 0) "+" else ""}$delta"
                    level = newLevel
                }
                "exp" -> {
                    exp = clamp(exp + delta, 0, 100)
                    logs += "经验 ${signed(delta)}"
                }
                else -> {
                    val def = pack.stat(rawKey)
                    val attr = pack.attr(rawKey)
                    val res = pack.resource(rawKey)
                    val old = values[rawKey] ?: 0
                    val new = old + delta
                    val clamped = when {
                        def != null -> clamp(new, 0, statMax(pack, state, def.key))
                        attr != null -> clamp(new, 1, attr.max)
                        res != null -> clamp(
                            new,
                            if (res.allowNegative) minOf(0, res.min) else res.min,
                            res.max,
                        )
                        else -> clamp(new, -999999, 999999)
                    }
                    values[rawKey] = clamped
                    val label = def?.label ?: attr?.label ?: res?.label ?: rawKey
                    if (clamped != old) logs += "$label ${signed(clamped - old)}"
                }
            }
        }

        val conditions = state.conditions.toMutableList()
        for (raw in resp.conditions) {
            val s = raw.trim()
            if (s.isBlank()) continue
            when {
                s.startsWith("-") -> {
                    val name = s.removePrefix("-").trim()
                    if (conditions.remove(name)) logs += "解除 $name"
                }
                s.startsWith("+") -> {
                    val name = s.removePrefix("+").trim()
                    if (name.isNotBlank() && name !in conditions) {
                        conditions += name
                        logs += "获得状态 $name"
                    }
                }
                else -> if (s !in conditions) {
                    conditions += s
                    logs += "获得状态 $s"
                }
            }
        }

        val inventory = state.inventory.toMutableList()
        for (raw in resp.items) {
            applyItemChange(inventory, raw.trim(), logs)
        }

        val relations = state.relations.toMutableMap()
        for ((rawKey, delta) in resp.relations) {
            val npc = pack.npc(rawKey)
            val id = npc?.id ?: rawKey
            if (delta == 0) continue
            val old = relations[id] ?: 0
            val new = clamp(old + delta, 0, 120)
            relations[id] = new
            val label = npc?.name ?: rawKey
            logs += "好感 $label ${signed(new - old)}"
        }

        val flags = state.flags.toMutableMap()
        flags.putAll(resp.flags)

        val quests = state.quests.toMutableList()
        for (u in resp.quests) {
            val id = u.id.trim()
            if (id.isBlank()) continue
            val idx = quests.indexOfFirst { it.id == id }
            val old = quests.getOrNull(idx)
            val status = u.status.ifBlank { old?.status ?: "active" }
            val merged = QuestState(
                id = id,
                title = u.title.ifBlank { old?.title ?: id }.take(40),
                status = status,
                objective = u.objective.ifBlank { old?.objective.orEmpty() }.take(80),
                note = u.note.ifBlank { old?.note.orEmpty() }.take(80),
            )
            if (idx >= 0) quests[idx] = merged else quests += merged
            logs += when {
                old == null -> "新任务 ${merged.title}"
                old.status != "done" && status == "done" -> "任务完成 ${merged.title}"
                old.status != "failed" && status == "failed" -> "任务失败 ${merged.title}"
                else -> "任务更新 ${merged.title}"
            }
        }

        val npcs = state.npcs.toMutableMap()
        pack.npcs.forEach { npc ->
            if (npc.id !in npcs) {
                npcs[npc.id] = NpcState(
                    id = npc.id,
                    name = npc.name,
                    role = npc.role,
                    faction = npc.faction,
                )
            }
        }
        fun mergeNpc(rawId: String, apply: (NpcState) -> NpcState) {
            val base = pack.npc(rawId)
            val id = base?.id ?: rawId.trim()
            if (id.isBlank()) return
            val old = npcs[id] ?: NpcState(
                id = id,
                name = base?.name ?: id,
                role = base?.role.orEmpty(),
                faction = base?.faction.orEmpty(),
            )
            npcs[id] = apply(old)
        }
        val seenTime = resp.time?.takeIf { it.isNotBlank() } ?: state.timeLabel
        for (u in resp.npcs) {
            mergeNpc(u.id) { old ->
                old.copy(
                    name = old.name.ifBlank { pack.npc(u.id)?.name ?: u.id },
                    location = u.location.ifBlank { old.location },
                    attitude = u.attitude.ifBlank { old.attitude },
                    note = u.note.ifBlank { old.note },
                    alive = u.alive ?: old.alive,
                    met = true,
                    firstSeen = old.firstSeen.ifBlank { seenTime },
                    lastSeen = seenTime,
                )
            }
            val display = npcs[pack.npc(u.id)?.id ?: u.id]?.name ?: u.id
            logs += "人物 $display 状态更新"
        }
        for (key in resp.relations.keys) {
            mergeNpc(key) { old ->
                old.copy(
                    met = true,
                    firstSeen = old.firstSeen.ifBlank { seenTime },
                    lastSeen = seenTime,
                )
            }
        }
        // 叙事、选项或任务中出现过的已登记人物，自动标记为已相遇。
        val mentionText = buildString {
            append(resp.narr).append(' ')
            resp.scene?.let { append(it).append(' ') }
            resp.options.forEach { append(it.text).append(' ') }
            resp.info.forEach { append(it).append(' ') }
            resp.quests.forEach { append(it.title).append(' ').append(it.objective).append(' ') }
        }
        if (mentionText.isNotBlank()) {
            for ((key, npc) in npcs.toList()) {
                if (!npc.met && npc.name.isNotBlank() && mentionText.contains(npc.name)) {
                    npcs[key] = npc.copy(
                        met = true,
                        firstSeen = seenTime,
                        lastSeen = resp.scene ?: state.location,
                    )
                }
            }
        }

        val newLocation = resp.scene?.takeIf { it.isNotBlank() } ?: state.location
        val unlocked = state.unlockedPlaces.toMutableList()
        fun unlockPlace(raw: String) {
            val q = raw.trim().removePrefix("+").trim()
            if (q.isBlank()) return
            val place = pack.places.firstOrNull {
                it.id == q || it.name == q || q.contains(it.name) || q.contains(it.id)
            }
            val id = place?.id ?: q
            if (id !in unlocked) {
                unlocked += id
                logs += "发现地点 ${place?.name ?: id}"
            }
        }
        resp.places.forEach(::unlockPlace)
        pack.places.filter { newLocation.contains(it.name) || newLocation.contains(it.id) }
            .forEach { unlockPlace(it.id) }

        val timeline = if (resp.narr.isNotBlank()) {
            val time = resp.time ?: state.timeLabel
            val scene = resp.scene ?: newLocation
            (state.timeline + "$time·$scene｜${resp.narr.take(60)}").takeLast(16)
        } else {
            state.timeline
        }

        // 高负荷类数值自动追加 / 解除状态
        pack.stats.filter { it.highIsBad }.forEach { def ->
            val cur = values[def.key] ?: return@forEach
            val max = statMax(pack, state, def.key)
            val ratio = if (max <= 0) 0f else cur.toFloat() / max
            val overload = "${def.label}过载"
            val runaway = "${def.label}失控"
            if (ratio < 0.8f) {
                conditions.remove(overload)
                conditions.remove(runaway)
            } else if (ratio >= 0.95f) {
                if (runaway !in conditions) conditions += runaway
                conditions.remove(overload)
            } else {
                if (overload !in conditions) conditions += overload
                conditions.remove(runaway)
            }
        }

        var ending = resp.ending?.takeIf { it.isNotBlank() }
        var deathReason: String? = state.deathReason
        var death = false
        if (ending == null) {
            val fatal = pack.stats.firstOrNull { it.fatalAtZero && (values[it.key] ?: 0) <= 0 }
            if (fatal != null) {
                death = true
                deathReason = "${fatal.label}归零"
                ending = when (fatal.key) {
                    "hp" -> "你的生命走到了尽头。"
                    else -> "${fatal.label}归零，你的意识沉入黑暗。"
                }
            }
        }

        val newState = state.copy(
            values = values,
            level = level,
            exp = exp,
            conditions = conditions.distinct(),
            inventory = inventory,
            relations = relations,
            flags = flags,
            timeLabel = resp.time?.takeIf { it.isNotBlank() } ?: state.timeLabel,
            location = newLocation,
            goal = resp.goal?.takeIf { it.isNotBlank() } ?: state.goal,
            deathReason = deathReason,
            quests = quests,
            npcs = npcs,
            unlockedPlaces = unlocked.distinct(),
            timeline = timeline,
        )
        return ApplyResult(newState, logs, ending, death)
    }

    fun statMax(pack: WorldPack, state: GameState, key: String): Int {
        val base = pack.stat(key)?.max ?: 100
        return (base + (state.maxMods[key] ?: 0)).coerceAtLeast(1)
    }

    fun compactState(pack: WorldPack, state: GameState): String {
        val sb = StringBuilder()
        sb.append(state.codeName.ifBlank { state.name })
        sb.append('/').append(state.gender).append('/').append(state.age)
        sb.append("|Lv").append(state.level)
        if (state.title.isNotBlank()) sb.append(' ').append(state.title)
        if (state.name.isNotBlank() && state.name != state.codeName) {
            sb.append("|name=").append(state.name)
        }
        pack.creation.origins.firstOrNull { it.id == state.originId }?.let {
            sb.append("|origin=").append(it.name)
        }
        if (state.appearance.isNotBlank()) sb.append("|appearance=").append(state.appearance.take(30))
        if (state.exp > 0) sb.append("|exp=").append(state.exp)

        val statParts = pack.stats.map { def ->
            val max = statMax(pack, state, def.key)
            "${def.key}=${state.values[def.key] ?: 0}/$max"
        }
        if (statParts.isNotEmpty()) sb.append("|").append(statParts.joinToString(" "))

        val attrParts = pack.attributes.map { "${it.key}=${state.values[it.key] ?: 0}" }
        if (attrParts.isNotEmpty()) sb.append("|").append(attrParts.joinToString(" "))

        val resParts = pack.resources.map { "${it.key}=${state.values[it.key] ?: 0}" }
        if (resParts.isNotEmpty()) sb.append("|").append(resParts.joinToString(" "))

        if (state.conditions.isNotEmpty()) sb.append("|cond=").append(state.conditions.joinToString("、"))
        if (state.location.isNotBlank()) sb.append("|loc=").append(state.location)
        if (state.timeLabel.isNotBlank()) sb.append("|time=").append(state.timeLabel)
        if (state.relations.isNotEmpty()) {
            val rel = state.relations.entries.sortedByDescending { it.value }.take(8).joinToString("、") { (id, v) ->
                val name = pack.npc(id)?.name ?: id
                "$name:$v"
            }
            sb.append("|rel=").append(rel)
        }
        if (state.inventory.isNotEmpty()) {
            sb.append("|inv=").append(state.inventory.joinToString("、") { "${it.name}x${it.qty}" })
        }
        val activeQuests = state.quests.filter { it.status == "active" }.take(5)
        if (activeQuests.isNotEmpty()) {
            sb.append("|quest=").append(
                activeQuests.joinToString("；") {
                    buildString {
                        append(it.id).append(':').append(it.title.take(30))
                        if (it.objective.isNotBlank() && it.objective != it.title) {
                            append('>').append(it.objective.take(40))
                        }
                    }
                }
            )
        }
        if (state.npcs.isNotEmpty()) {
            val runtime = state.npcs.values
                .filter { it.met || it.manual || it.lastSeen.isNotBlank() || it.location.isNotBlank() || it.attitude.isNotBlank() }
                .take(8)
            if (runtime.isNotEmpty()) {
                sb.append("|npc=").append(
                    runtime.joinToString("；") { npc ->
                        buildString {
                            append(npc.name.ifBlank { npc.id })
                            if (npc.role.isNotBlank()) append('/').append(npc.role.take(12))
                            val favor = state.relations[npc.id]
                            if (favor != null) append(':').append(favor)
                            if (npc.location.isNotBlank()) append('@').append(npc.location.take(20))
                            if (npc.attitude.isNotBlank()) append('(').append(npc.attitude.take(16)).append(')')
                            if (npc.note.isNotBlank()) append('[').append(npc.note.take(20)).append(']')
                            if (!npc.alive) append(" 已死亡")
                        }
                    }
                )
            }
        }
        if (state.unlockedPlaces.isNotEmpty()) {
            val names = state.unlockedPlaces.take(10).map { id -> pack.places.firstOrNull { it.id == id }?.name ?: id }
            sb.append("|known=").append(names.joinToString("、"))
        }
        if (state.goal.isNotBlank()) sb.append("|goal=").append(state.goal)
        if (state.flags.isNotEmpty()) {
            sb.append("|flags=").append(
                state.flags.entries.take(8).joinToString("、") { "${it.key}:${it.value}" }
            )
        }
        if (state.note.isNotBlank()) sb.append("|背景=").append(state.note.take(60))
        return sb.toString()
    }

    private fun signed(v: Int): String = if (v >= 0) "+$v" else "$v"

    private fun applyItemChange(inventory: MutableList<InventoryItem>, raw: String, logs: MutableList<String>) {
        if (raw.isBlank()) return
        val sign = when {
            raw.startsWith("-") || raw.startsWith("−") -> -1
            raw.startsWith("+") -> 1
            else -> 1
        }
        var text = raw.removePrefix("+").removePrefix("-").removePrefix("−").trim()
        if (text.isBlank()) return
        val qtyRegex = Regex("(?:[x×*]\\s*(\\d+))$")
        val m = qtyRegex.find(text)
        val qty = m?.groupValues?.get(1)?.toIntOrNull() ?: 1
        if (m != null) text = text.substring(0, m.range.first).trim()
        if (text.isBlank()) return
        val idx = inventory.indexOfFirst { it.name == text }
        if (sign < 0) {
            if (idx >= 0) {
                val item = inventory[idx]
                val left = item.qty - qty
                if (left <= 0) inventory.removeAt(idx) else inventory[idx] = item.copy(qty = left)
                logs += "失去 $text x$qty"
            }
        } else {
            if (idx >= 0) {
                inventory[idx] = inventory[idx].copy(qty = inventory[idx].qty + qty)
            } else {
                inventory += InventoryItem(text, qty)
            }
            logs += "获得 $text x$qty"
        }
    }

    private fun parseItemSpec(raw: String): Pair<String, Int> {
        var text = raw.trim().removePrefix("+").trim()
        if (text.isBlank()) return "" to 1
        val m = Regex("(?:[x×*]\\s*(\\d+))$").find(text)
        val qty = m?.groupValues?.get(1)?.toIntOrNull() ?: 1
        if (m != null) text = text.substring(0, m.range.first).trim()
        return text to qty.coerceAtLeast(1)
    }

    private fun addItem(list: MutableList<InventoryItem>, name: String, qty: Int) {
        val idx = list.indexOfFirst { it.name == name }
        if (idx >= 0) list[idx] = list[idx].copy(qty = list[idx].qty + qty) else list += InventoryItem(name, qty)
    }
}
