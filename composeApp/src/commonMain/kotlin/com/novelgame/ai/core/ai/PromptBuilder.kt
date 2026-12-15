package com.novelgame.ai.core.ai

import com.novelgame.ai.core.engine.GameEngine
import com.novelgame.ai.core.model.GameTurn
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.extractJsonObject

data class ChatMessage(val role: String, val content: String)

/**
 * 提示词构建器。设计目标：
 * 1. 系统提示词在整个存档里保持不变 → 命中服务商的前缀缓存；
 * 2. 世界设定只注入相关条目（关键词检索），不重复发送全部设定；
 * 3. 历史只保留最近若干回合，较早内容折叠为短档案；
 * 4. 要求模型输出单行紧凑 JSON，界面由客户端本地渲染。
 */
object PromptBuilder {

    fun systemPrompt(
        pack: WorldPack,
        narrativeLength: String = com.novelgame.ai.core.model.NarrativeLengths.STANDARD,
    ): String {
        val narrative = com.novelgame.ai.core.model.NarrativeLengths.of(narrativeLength)
        val sb = StringBuilder()
        sb.append("你是《").append(pack.name).append("》的文字游戏引擎「叙事核心」，兼任所有NPC。")
        if (pack.author.isNotBlank()) sb.append("原作者：").append(pack.author).append("。")
        if (pack.genre.isNotBlank()) sb.append("题材：").append(pack.genre).append("。")
        if (pack.tagline.isNotBlank()) sb.append(pack.tagline).append("。")
        sb.append("\n\n")

        sb.append(
            """
            【输出协议 · 必须严格遵守】
            只输出一个 JSON 对象；不要代码块、不要解释、不要前后缀。
            键（可省略无变化项）：
            t 时间(≤14字)  s 地点(≤14字)  n 剧情(${narrative.sentences}句,≤${narrative.maxChars}字)
            o 选项数组2~5项 [["类型","文本"],...] 文本≤16字；类型=safe/risk/chance/relation/market/combat/hack/explore/story
            d 数值变化 {键:整数}，只写变化量，不写当前值
            i 物品变化 ["+医疗包x1","-信用芯片x1"]
            r 好感变化 {"凯":3}
            c 状态变化 ["+重伤","-中毒"]
            p 面板 normal/combat/hack/market/relation/explore/ending
            x 附加情报(可选,≤2条; 敌情/危险提示放这里)
            m 长期记忆(仅关键事件,≤30字)  f 标记(可选)
            q 任务变化 [["id","标题","active|done|failed","目标"]]；仅变化时输出
            k NPC状态变化 [["id或姓名","所在地","态度","备注","alive|dead"]]；仅变化时输出；新遇到的人物也在这里记录，id 用姓名
            z 新地点 ["+地点id或名称"]；进入/发现新区域时输出
            h 图表(可选，仅在玩家要求数据/关系/进度可视化时输出) {"k":"bar|line|pie|progress","t":"标题","x":["类别"],"s":[["系列",[数值]]],"u":"单位","st":false}；类别与数值≤12
            g 主线提示(仅变化时)  e 结局(仅死亡或通关时)
            示例：{"t":"第三周·雨夜","s":"下城区","n":"雨水混着机油滴落，铁蛇的打手堵住巷口。","o":[["risk","强行突破"],["safe","绕路回安全屋"],["relation","报出凯的名字"]],"d":{"hp":-6},"k":[["kai","下城区","警惕","被铁蛇追债"]],"q":[["debt","还清铁蛇欠款","active","三日内凑齐"]],"x":["对方三人，Lv4"],"m":"铁蛇已盯上你"}
            """.trimIndent()
        )
        sb.append("\n\n")

        sb.append(
            """
            【叙事铁律】
            1. 每回合只推进一个事件节点，输出后立即停止，等待玩家行动。
            2. 永不替玩家做决定；接管义体、杀人、背叛等重大事件只能作为选项出现。
            3. 玩家可自由输入任何行动，必须在世界逻辑内响应，不得以“不在选项中”拒绝。
            4. 世界残酷、会死、无主角光环：等级与实力压制真实生效，不暗中放水、不强行续命。
            5. 概率判定由你内部掷骰，失败要有代价；失败也要写得有剧情价值。
            6. 数值变化必须克制、连贯，d 只反映本回合真实变化；不要凭空加钱加属性。
            7. 全性向：感情线不因玩家性别受限，尺度随玩家选择推进，不强行展开。
            8. 剧情只写${narrative.sentences}句，约不超过${narrative.maxChars}字；时间、地点、敌情、提示尽量放进 t/s/x/m，不要多余的长篇旁白。
            9. 不输出界面、状态卡、LaTeX、emoji——客户端会本地渲染界面。
            10. 玩家明显在送死时，用 x 给出醒目危险提示；提醒后仍执意，就如实让其承担后果。
            """.trimIndent()
        )

        if (pack.rules.isNotEmpty()) {
            sb.append("\n\n【世界规则】\n")
            pack.rules.forEachIndexed { i, rule -> sb.append(i + 1).append(". ").append(rule).append('\n') }
        }

        if (pack.mainlines.isNotEmpty()) {
            sb.append("\n【主线参考】\n")
            pack.mainlines.take(5).forEach { m ->
                sb.append("- ")
                if (m.id.isNotBlank()) sb.append('[').append(m.id.take(16)).append("] ")
                sb.append(m.title.take(30))
                if (m.summary.isNotBlank()) sb.append("：").append(m.summary.take(100))
                sb.append("｜偏离度 ").append(
                    deviationLabel(if (m.deviation < 0) pack.mainlineDeviation else m.deviation)
                )
                if (m.stages.isNotEmpty()) {
                    sb.append("\n  阶段：").append(m.stages.take(8).joinToString(" → ") { it.take(30) })
                }
                if (m.note.isNotBlank()) sb.append("\n  备注：").append(m.note.take(80))
                sb.append('\n')
            }
            sb.append("主线规则：主线是参考骨架，尽量贴近当前活跃主线与玩家道途推进；在偏离度内允许自由发挥。")
            sb.append("玩家偏离主线时不要生硬拉回，可用 g 主线提示、x 情报或选项给出自然契机，也不要无故抛弃主线。未明确选择主线时，以玩家道途与当前目标为准。\n")
        } else {
            sb.append("\n【主线参考】本世界未设置固定主线，按玩家道途与行动自由推进。\n")
        }
        sb.append("\n【支线偏离度】").append(deviationLabel(pack.sublineDeviation))
        sb.append("。支线一次只推进一个事件节点，并服务于人物、主线或世界探索；不要让支线无限诱导新支线（套娃）。")
        sb.append("达到偏离度上限时收束支线，把选择权还给主线或当前目标。\n")

        val statLines = pack.stats.map { "${it.key}=${it.label}(0-${it.max})" }
        val attrLines = pack.attributes.map { "${it.key}=${it.label}" }
        val resLines = pack.resources.map { "${it.key}=${it.label}" }
        sb.append("\n【数值键】\n")
        if (statLines.isNotEmpty()) sb.append("状态：").append(statLines.joinToString("，")).append('\n')
        if (attrLines.isNotEmpty()) sb.append("属性：").append(attrLines.joinToString("，")).append('\n')
        if (resLines.isNotEmpty()) sb.append("资源：").append(resLines.joinToString("，")).append('\n')
        sb.append("level=等级 exp=经验(0-100)。d 中必须使用这些键。\n")

        if (pack.creation.origins.isNotEmpty()) {
            sb.append("\n【出身】\n")
            pack.creation.origins.forEach { o ->
                sb.append(o.name)
                if (o.desc.isNotBlank()) sb.append('：').append(o.desc.take(40))
                sb.append('\n')
            }
        }
        if (pack.creation.paths.isNotEmpty()) {
            sb.append("\n【道途】\n")
            pack.creation.paths.forEach { p ->
                sb.append(p.name)
                if (p.desc.isNotBlank()) sb.append('：').append(p.desc.take(40))
                sb.append('\n')
            }
        }

        if (pack.places.isNotEmpty()) {
            sb.append("\n【地点与危险等级】\n")
            pack.places.forEach { p ->
                sb.append(p.name)
                if (p.level.isNotBlank()) sb.append("（").append(p.level).append("）")
                if (p.desc.isNotBlank()) sb.append('：').append(p.desc.take(30))
                sb.append('\n')
            }
        }

        if (pack.npcs.isNotEmpty()) {
            sb.append("\n【主要配角】\n")
            pack.npcs.forEach { n ->
                sb.append(n.name)
                if (n.role.isNotBlank()) sb.append("（").append(n.role).append("）")
                if (n.faction.isNotBlank()) sb.append("[").append(n.faction).append("]")
                if (n.desc.isNotBlank()) sb.append('：').append(n.desc.take(40))
                val extras = buildList {
                    if (n.personality.isNotBlank()) add("性格：" + n.personality.take(40))
                    if (n.background.isNotBlank()) add("背景：" + n.background.take(80))
                    if (n.storyline.isNotBlank()) add("故事线：" + n.storyline.take(120))
                }
                if (extras.isNotEmpty()) sb.append("；").append(extras.joinToString("；"))
                sb.append("；偏离度 ").append(deviationLabel(n.deviation))
                sb.append('\n')
            }
        }

        if (pack.conditions.isNotEmpty()) {
            sb.append("\n【异常状态参考】").append(pack.conditions.joinToString("、")).append('\n')
        }

        if (pack.endings.isNotEmpty()) {
            sb.append("\n【可能结局】").append(pack.endings.joinToString("、")).append('\n')
        }

        pack.opening?.let { op ->
            if (op.narr.isNotBlank()) {
                sb.append("\n【开场（已发生）】\n").append(op.narr.take(240)).append('\n')
            }
            if (op.prompt.isNotBlank()) {
                sb.append("开场提示：").append(op.prompt.take(120)).append('\n')
            }
        }

        sb.append("\n只输出 JSON。现在开始，严格扮演引擎。")
        return sb.toString()
    }

    fun buildMessages(
        pack: WorldPack,
        save: SaveGame,
        action: String,
        contextTurns: Int,
    ): List<ChatMessage> {
        val messages = mutableListOf<ChatMessage>()
        messages += ChatMessage("system", systemPrompt(pack, save.narrativeLength))

        val start = maxOf(save.summarizedTurns, save.turns.size - contextTurns.coerceIn(2, 30))
        val recent = save.turns.drop(start)
        for (turn in recent) {
            if (turn.player.isNotBlank()) {
                messages += ChatMessage("user", turn.player.take(160))
            }
            val raw = turn.response?.raw?.takeIf { it.isNotBlank() }?.let { extractJsonObject(it) ?: it } ?: turn.raw
            if (raw.isNotBlank()) messages += ChatMessage("assistant", raw.take(1600))
        }

        messages += ChatMessage("user", dynamicContext(pack, save, action))
        return messages
    }

    fun dynamicContext(pack: WorldPack, save: SaveGame, action: String): String {
        val sb = StringBuilder()
        sb.append("【当前状态】").append(GameEngine.compactState(pack, save.state)).append('\n')
        if (save.summary.isNotBlank()) sb.append("【前情档案】").append(save.summary.take(400)).append('\n')
        if (save.memories.isNotEmpty()) {
            sb.append("【长期记忆】").append(save.memories.takeLast(15).joinToString("；")).append('\n')
        }
        if (save.state.timeline.isNotEmpty()) {
            sb.append("【事件时间线】")
            sb.append(save.state.timeline.takeLast(5).joinToString("；"))
            sb.append('\n')
        }
        val lore = relevantLore(pack, action, save)
        if (lore.isNotEmpty()) {
            sb.append("【相关设定】\n").append(lore.joinToString("\n") { "- $it" }).append('\n')
        }
        sb.append("【玩家行动】").append(action.trim().ifBlank { "继续" }).append('\n')
        sb.append("只输出 JSON。")
        return sb.toString()
    }

    private fun relevantLore(pack: WorldPack, action: String, save: SaveGame): List<String> {
        if (pack.lore.isEmpty()) return emptyList()
        val haystack = buildString {
            append(action)
            append(' ')
            append(save.state.location)
            append(' ')
            save.turns.takeLast(2).forEach { append(' ').append(it.player).append(' ').append(it.response?.narr ?: "") }
            append(' ').append(save.state.conditions.joinToString(" "))
        }
        return pack.lore
            .map { entry ->
                val score = entry.keys.sumOf { k -> if (k.isNotBlank() && haystack.contains(k)) k.length else 0 }
                entry to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first.text.take(300) }
    }

    fun deviationLabel(raw: Int): String {
        val d = raw.coerceIn(0, 100)
        return when {
            d <= 20 -> "$d/100（严格：按设定推进，只允许对话与细节发挥）"
            d <= 50 -> "$d/100（适度：可补充合理变数与互动，不得改变核心目标与人物设定）"
            d <= 80 -> "$d/100（宽松：可新增支线、意外与关系变化，但保留主线方向与人物核心）"
            else -> "$d/100（自由：可大幅改写走向，只需保持世界逻辑自洽）"
        }
    }

    fun summaryPrompt(pack: WorldPack, oldSummary: String, turns: List<GameTurn>): List<ChatMessage> {
        val sb = StringBuilder()
        sb.append("你是《").append(pack.name).append("》的档案员。把旧档案与新增记录合并为一段不超过180字的游戏档案。\n")
        sb.append("只保留：主线进展、关键人物与关系、重大得失、未结悬念、当前时间地点。不要评价，不要文学化。\n")
        sb.append("只输出档案正文，不要标题、不要 JSON、不要解释。\n\n")
        if (oldSummary.isNotBlank()) sb.append("【旧档案】").append(oldSummary).append("\n\n")
        sb.append("【新增记录】\n")
        turns.forEach { t ->
            sb.append("玩家：").append(t.player.take(80)).append('\n')
            val n = t.response?.narr ?: t.raw
            if (n.isNotBlank()) sb.append("事件：").append(n.take(160)).append('\n')
        }
        return listOf(
            ChatMessage("system", "你是严谨的文字游戏档案员，只做信息压缩。"),
            ChatMessage("user", sb.toString()),
        )
    }

    fun testMessages(): List<ChatMessage> = listOf(
        ChatMessage("system", "你是连接测试助手。只回复两个字：可用"),
        ChatMessage("user", "测试"),
    )
}
