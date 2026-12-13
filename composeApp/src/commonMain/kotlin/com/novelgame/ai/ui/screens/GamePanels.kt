package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.core.engine.GameEngine
import com.novelgame.ai.core.model.ChartSeries
import com.novelgame.ai.core.model.GameState
import com.novelgame.ai.core.model.GameTurn
import com.novelgame.ai.core.model.TurnChart
import com.novelgame.ai.core.model.Usage
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.ui.components.ChartBody
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.NeonPanel
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.components.StatBar
import com.novelgame.ai.ui.theme.Palette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusCard(pack: WorldPack, state: GameState, p: Palette) {
    NeonPanel(
        palette = p,
        title = "状态卡",
        subtitle = state.timeLabel.ifBlank { "—" },
        accent = p.accent,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.codeName.ifBlank { state.name },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${state.gender} · ${state.age}岁 · Lv${state.level} ${state.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                )
            }
            if (state.pathId.isNotBlank()) {
                val pathName = pack.creation.paths.firstOrNull { it.id == state.pathId }?.name
                if (pathName != null) Pill(pathName, p.purple, p)
            }
        }

        if (pack.stats.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            pack.stats.forEach { def ->
                val max = GameEngine.statMax(pack, state, def.key)
                val color = com.novelgame.ai.ui.theme.parseColor(def.color, p.blue)
                if (def.bar) {
                    StatBar(
                        label = def.label,
                        value = state.values[def.key] ?: 0,
                        max = max,
                        color = color,
                        track = p.panelAlt,
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(def.label, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${state.values[def.key] ?: 0}/$max${def.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
        }

        if (pack.attributes.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            SectionLabel("属性", p)
            Spacer(Modifier.height(5.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                pack.attributes.forEach { attr ->
                    Pill("${attr.label} ${state.values[attr.key] ?: 0}", p.accentBright, p)
                }
            }
        }

        if (pack.resources.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pack.resources.forEach { res ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(com.novelgame.ai.ui.theme.parseColor(res.color, p.gold))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(res.label, style = MaterialTheme.typography.labelSmall, color = p.muted)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            (state.values[res.key] ?: 0).toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = com.novelgame.ai.ui.theme.parseColor(res.color, p.gold),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("异常", style = MaterialTheme.typography.labelSmall, color = p.muted)
            Spacer(Modifier.width(8.dp))
            if (state.conditions.isEmpty()) {
                Text("无", style = MaterialTheme.typography.labelSmall, color = p.green)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.conditions.forEach { Pill(it, p.danger, p) }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        HintText("所在 ${state.location.ifBlank { "未知" }} · ${state.timeLabel.ifBlank { "时间未定" }}", p)
        if (state.goal.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "主线：${state.goal}",
                style = MaterialTheme.typography.bodySmall,
                color = p.gold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (pack.statusHint.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            HintText(pack.statusHint, p)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("本地渲染", p.accent, p)
            Spacer(Modifier.width(6.dp))
            Pill("0 Token", p.green, p)
        }
    }
}

@Composable
fun QuestPanel(state: GameState, p: Palette) {
    val sorted = state.quests.sortedWith(
        compareBy(
            { when (it.status) { "active" -> 0; "done" -> 1; else -> 2 } },
            { it.id },
        )
    )
    NeonPanel(
        p,
        title = "任务",
        subtitle = "${state.quests.count { it.status == "active" }} 进行中",
        accent = p.gold,
    ) {
        if (sorted.isEmpty()) {
            HintText("暂无任务。剧情推进时会自动登记；也可让 AI 在 q 字段中新增。", p)
            return@NeonPanel
        }
        sorted.forEach { quest ->
            val color = when (quest.status) {
                "done" -> p.green
                "failed" -> p.danger
                else -> p.gold
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        when (quest.status) { "done" -> "已完成"; "failed" -> "失败"; else -> "进行中" },
                        color,
                        p,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        quest.title.ifBlank { quest.id },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (quest.objective.isNotBlank() && quest.objective != quest.title) {
                    Text(
                        quest.objective,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
                        modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                    )
                }
                if (quest.note.isNotBlank()) {
                    Text(
                        quest.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted.copy(alpha = 0.8f),
                        modifier = Modifier.padding(start = 2.dp, top = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RelationsPanel(pack: WorldPack, state: GameState, p: Palette) {
    NeonPanel(p, title = "关系", subtitle = "好感 0~120", accent = p.pink) {
        if (pack.npcs.isEmpty()) {
            HintText("这个世界还没有登记可攻略角色。", p)
            return@NeonPanel
        }
        pack.npcs.take(8).forEach { npc ->
            val favor = state.relations[npc.id] ?: 0
            val runtime = state.npcs[npc.id]
            Column(Modifier.padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(npc.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (runtime?.alive == false) {
                        Pill("已死亡", p.danger, p)
                        Spacer(Modifier.width(6.dp))
                    } else if (!runtime?.attitude.isNullOrBlank()) {
                        Pill(runtime?.attitude.orEmpty(), p.pink, p)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        favorLabel(favor),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.pink,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(favor.toString(), style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.panelAlt)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((favor / 120f).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(if (runtime?.alive == false) p.muted else p.pink)
                    )
                }
                val meta = listOfNotNull(
                    npc.role.takeIf { it.isNotBlank() },
                    runtime?.location?.takeIf { it.isNotBlank() }?.let { "在 $it" },
                    runtime?.note?.takeIf { it.isNotBlank() }?.take(30),
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
        }
    }
}

@Composable
fun InventoryPanel(state: GameState, p: Palette) {
    NeonPanel(p, title = "背包", subtitle = "${state.inventory.sumOf { it.qty }} 件", accent = p.gold) {
        if (state.inventory.isEmpty()) {
            HintText("空空如也。去黑市或委托里弄点装备。", p)
            return@NeonPanel
        }
        state.inventory.forEach { item ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.gold)
                )
                Spacer(Modifier.width(8.dp))
                Text(item.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("x${item.qty}", style = MaterialTheme.typography.labelLarge, color = p.gold)
            }
        }
    }
}

@Composable
fun MapPanel(pack: WorldPack, state: GameState, p: Palette) {
    NeonPanel(p, title = "地图", subtitle = state.location.ifBlank { "位置未知" }, accent = p.green) {
        if (pack.places.isEmpty()) {
            HintText("世界包未登记地点。", p)
            return@NeonPanel
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(p.accentBright.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("当前位置", style = MaterialTheme.typography.labelSmall, color = p.muted)
                Text(
                    state.location.ifBlank { "未知区域" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.accentBright,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        pack.places.forEach { place ->
            val current = state.location.contains(place.name) || state.location.contains(place.id)
            val unlocked = current || place.id in state.unlockedPlaces
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (current) p.accentBright.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                current -> p.accentBright.copy(alpha = 0.25f)
                                unlocked -> p.panelAlt
                                else -> p.panelAlt.copy(alpha = 0.4f)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (unlocked) Icons.Outlined.Person else Icons.Outlined.Lock,
                        contentDescription = if (current) "当前位置" else if (unlocked) "已探索" else "未探索",
                        tint = if (current) p.accentBright else p.muted,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .then(if (unlocked) Modifier else Modifier.alpha(0.42f).blur(4.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(place.name, style = MaterialTheme.typography.bodyMedium)
                        if (current) {
                            Spacer(Modifier.width(6.dp))
                            Pill("当前位置", p.accentBright, p)
                        } else if (unlocked && place.level.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Pill(place.level, p.green, p)
                        }
                        if (!unlocked) {
                            Spacer(Modifier.width(6.dp))
                            Text("未探索", style = MaterialTheme.typography.labelSmall, color = p.muted)
                        }
                    }
                    if (place.desc.isNotBlank()) {
                        Text(place.desc, style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 2)
                    }
                }
                if (unlocked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(5) { i ->
                            Box(
                                Modifier
                                    .size(width = 10.dp, height = 5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (i < place.danger) p.danger else p.panelAlt)
                            )
                        }
                    }
                } else {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = p.muted.copy(alpha = 0.5f), modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun SessionStatsPanel(p: Palette, turns: List<GameTurn>, usage: Usage) {
    NeonPanel(p, title = "Token 统计", accent = p.green) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SmallStat("总 Token", formatTokens(usage.totalTokens), p)
            SmallStat("缓存命中", formatTokens(usage.cachedTokens), p, p.green)
            SmallStat("命中率", usage.cacheRate?.let { "$it%" } ?: "—", p, p.green)
            SmallStat("调用", usage.calls.toString(), p)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SmallStat("回合", turns.size.toString(), p)
            SmallStat("输入", formatTokens(usage.promptTokens), p)
            SmallStat("输出", formatTokens(usage.completionTokens), p)
            SmallStat("估算节省", formatTokens(usage.savedEstimate), p, p.accentBright)
        }
        Spacer(Modifier.height(8.dp))
        TokenCharts(turns, usage, p, compact = true)
        Spacer(Modifier.height(5.dp))
        HintText("缓存命中率 = 缓存命中 Token / 可缓存输入 Token；服务商未上报时显示 —。面板与状态卡由本地渲染。", p)
    }
}

@Composable
fun TokenCharts(turns: List<GameTurn>, usage: Usage, p: Palette, compact: Boolean = false) {
    val recent = turns.takeLast(if (compact) 8 else 12)
    if (recent.any { it.totalTokens > 0 }) {
        SectionLabel("每回合 Token", p)
        Spacer(Modifier.height(3.dp))
        ChartBody(
            TurnChart(
                kind = "bar",
                title = "每回合 Token",
                categories = recent.map { it.id.toString() },
                series = listOf(
                    ChartSeries("输入", recent.map { it.promptTokens.toDouble() }),
                    ChartSeries("输出", recent.map { it.completionTokens.toDouble() }),
                ),
                unit = "tok",
                stacked = true,
            ),
            p,
            compact = compact,
        )
    }
    if (!compact && usage.cacheInputTokens > 0) {
        Spacer(Modifier.height(10.dp))
        SectionLabel("缓存命中", p)
        Spacer(Modifier.height(3.dp))
        val hit = usage.cachedTokens.toDouble().coerceAtLeast(0.0)
        val miss = (usage.cacheInputTokens - usage.cachedTokens).coerceAtLeast(0).toDouble()
        ChartBody(
            TurnChart(
                kind = "pie",
                title = "缓存命中",
                categories = listOf("命中", "未命中"),
                series = listOf(ChartSeries("Token", listOf(hit, miss))),
                unit = "tok",
            ),
            p,
        )
    }
    if (recent.none { it.totalTokens > 0 }) {
        HintText("还没有 Token 记录；完成一个回合后会显示输入/输出走势。", p)
    }
}

@Composable
private fun SmallStat(label: String, value: String, p: Palette, color: Color = p.text) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted)
    }
}

fun formatTokens(v: Long): String = when {
    v >= 1_000_000 -> oneDecimal(v / 1_000_000.0) + "M"
    v >= 10_000 -> oneDecimal(v / 1000.0) + "k"
    else -> v.toString()
}

private fun oneDecimal(value: Double): String {
    val scaled = (value * 10).toLong()
    return "${scaled / 10}.${scaled % 10}"
}

fun favorLabel(v: Int): String = when {
    v >= 100 -> "生死相随"
    v >= 80 -> "伴侣"
    v >= 60 -> "暧昧"
    v >= 40 -> "搭档"
    v >= 20 -> "相识"
    else -> "陌生"
}

@Composable
fun HelpContent(p: Palette) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("怎么玩", p)
        Text(
            "点击选项，或在底部输入任何你想做的事。AI 会在世界逻辑内响应，不会因为“不在选项里”拒绝你。",
            style = MaterialTheme.typography.bodyMedium,
        )
        SectionLabel("指令", p)
        Text(
            "面板 / 背包 / 关系 / 地图 / 存档 / 帮助 是本地功能，不消耗 Token。\n" +
                "行动 / 黑市 / 黑客 / 修炼 等是叙事指令，会向 AI 发送一句简短行动。",
            style = MaterialTheme.typography.bodyMedium,
        )
        SectionLabel("省 Token 原理", p)
        Text(
            "1. 界面由客户端渲染，AI 只回紧凑 JSON（t/s/n/o/d…），不再手写 LaTeX 面板；\n" +
                "2. 数值由本地引擎结算，AI 只给变化量，避免反复重发完整状态卡；\n" +
                "3. 系统提示词固定，命中服务商前缀缓存；\n" +
                "4. 只带最近几回合，较早剧情压缩成档案；\n" +
                "5. 世界设定按关键词检索注入，不整本重发；\n" +
                "6. 创角与开局选项本地完成，0 Token。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        SectionLabel("数据与隐私", p)
        Text(
            "对话、存档、API Key 只写入本机。可选同步到你自己的 WebDAV / S3。平台没有服务器，也不收集任何内容。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        SectionLabel("死亡与失败", p)
        Text(
            "这个世界会死人。等级压制、神经负荷、通缉度都真实生效。状态归零就是结局；可以读档，但不能指望 AI 放水。",
            style = MaterialTheme.typography.bodySmall,
            color = p.danger,
        )
    }
}
