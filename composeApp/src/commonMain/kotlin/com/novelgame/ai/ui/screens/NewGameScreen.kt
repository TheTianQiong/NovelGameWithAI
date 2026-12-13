package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.core.model.CharacterSetup
import com.novelgame.ai.core.model.NarrativeLengths
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.ui.components.DarkField
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.NeonPanel
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.components.SettingSlider
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.Palette
import com.novelgame.ai.ui.theme.palette
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewGameScreen(pack: WorldPack) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val creation = pack.creation

    var name by remember { mutableStateOf("") }
    var codeName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(creation.genders.firstOrNull() ?: "男") }
    var age by remember { mutableStateOf(creation.ageDefault.toFloat()) }
    var appearance by remember { mutableStateOf("") }
    var originId by remember { mutableStateOf(creation.origins.firstOrNull()?.id ?: "") }
    var pathId by remember { mutableStateOf(creation.paths.firstOrNull()?.id ?: "") }
    var note by remember { mutableStateOf("") }
    var providerId by remember { mutableStateOf(app.settings.activeProviderId) }
    var narrativeLength by remember { mutableStateOf(app.settings.defaultNarrativeLength) }
    var talents by remember { mutableStateOf(setOf<String>()) }
    var attrs by remember {
        mutableStateOf(
            pack.attributes.associate { it.key to it.start.coerceAtLeast(creation.statMin) }.toMutableMap()
        )
    }

    val attrTotal = attrs.values.sum()
    val remaining = creation.statBudget - attrTotal
    val talentCost = creation.talents.filter { it.id in talents }.sumOf { it.cost.coerceAtLeast(0) }
    val talentLeft = creation.talentPoints - talentCost
    val canStart = name.isNotBlank() &&
        (creation.origins.isEmpty() || originId.isNotBlank()) &&
        (creation.paths.isEmpty() || pathId.isNotBlank()) &&
        remaining == 0 &&
        talentLeft >= 0

    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compactHeader = maxWidth < 520.dp
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "返回", p) { app.back() }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        pack.name,
                        style = if (compactHeader) MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(
                        "作者 ${pack.author} · 本地创角",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
                        maxLines = 1,
                    )
                }
                if (!compactHeader) {
                    Pill(pack.genre.ifBlank { "自定义世界" }, p.accentBright, p)
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeonPanel(p, title = "基础信息", accent = p.accentBright) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HintText(
                        "随机生成姓名、性别、年龄与外貌；仍可修改，最终由你确认。",
                        p,
                        Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    GhostButton("随机基础信息", p, icon = Icons.Outlined.Shuffle) {
                        val pool = creation.genders.filter { it != "自定义" }.ifEmpty { listOf("男") }
                        name = RANDOM_NAMES.random()
                        codeName = RANDOM_CODENAMES.random()
                        gender = pool.random()
                        val lo = creation.ageMin.coerceAtLeast(1)
                        val hi = creation.ageMax.coerceAtLeast(lo)
                        age = Random.nextInt(lo, hi + 1).toFloat()
                        appearance = RANDOM_APPEARANCES.random()
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkField(name, { name = it }, "姓名 *", p, Modifier.weight(1f), placeholder = "你在这个世界的名字")
                    DarkField(codeName, { codeName = it }, "代号（可选）", p, Modifier.weight(1f), placeholder = "如：灰烬")
                }
                Spacer(Modifier.height(8.dp))
                SectionLabel("性别", p)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    creation.genders.forEach { g ->
                        Pill(g, p.accentBright, p, filled = g == gender, onClick = { gender = g })
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingSlider(
                    "年龄",
                    age,
                    creation.ageMin.toFloat()..creation.ageMax.toFloat(),
                    { age = it },
                    p,
                    steps = 0,
                    valueLabel = { it.toInt().toString() },
                )
                Spacer(Modifier.height(6.dp))
                DarkField(
                    appearance, { appearance = it }, "外貌", p,
                    placeholder = "简短描述，AI 会据此判定魅力与初见印象",
                    singleLine = false, minLines = 2,
                )
                if (creation.freeBackground) {
                    Spacer(Modifier.height(8.dp))
                    DarkField(
                        note, { note = it }, "自定义背景（可选）", p,
                        placeholder = "任何想补充的设定：旧伤、执念、隐藏身份……会写入 AI 上下文",
                        singleLine = false, minLines = 2,
                    )
                }
            }

            NeonPanel(p, title = "AI 服务商", subtitle = "此存档固定使用", accent = p.green) {
                Text(
                    "选择本存档要使用的 AI。之后可在游戏菜单或「设置 · 存档」中更换；中途更换会失去新服务商的前缀缓存。",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    app.settings.providers.forEach { provider ->
                        val selected = provider.id == providerId
                        val configured = provider.apiKey.isNotBlank() ||
                            provider.baseUrl.contains("localhost") ||
                            provider.baseUrl.contains("127.0.0.1")
                        Pill(
                            provider.name + if (configured) "" else " · 未配置",
                            if (configured) p.accentBright else p.gold,
                            p,
                            filled = selected,
                            onClick = { providerId = provider.id },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                HintText(
                    "默认服务商：${app.settings.active()?.name ?: "未配置"} · 可在「设置 · AI 服务」修改默认。",
                    p,
                )
            }

            NeonPanel(p, title = "叙事长度", subtitle = "本存档固定", accent = p.purple) {
                Text(
                    "决定 AI 每回合写多少剧情。长度写入存档并进入系统提示词；开局后可在游戏菜单中修改，但会重建提示词缓存。",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NarrativeLengths.all.forEach { spec ->
                        Pill(
                            "${spec.label} · ≤${spec.maxChars}字",
                            p.purple,
                            p,
                            filled = spec.id == narrativeLength,
                            onClick = { narrativeLength = spec.id },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                HintText(NarrativeLengths.of(narrativeLength).hint, p)
            }

            if (creation.origins.isNotEmpty()) {
                NeonPanel(p, title = "出身", subtitle = "十选一", accent = p.blue) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        creation.origins.forEach { origin ->
                            val selected = origin.id == originId
                            SelectableRow(
                                selected = selected,
                                accent = p.blue,
                                palette = p,
                                onClick = { originId = origin.id },
                                title = origin.name,
                                desc = origin.desc,
                                tags = origin.mods.entries.map { (k, v) -> modLabel(pack, k, v) },
                            )
                        }
                    }
                }
            }

            if (creation.paths.isNotEmpty()) {
                NeonPanel(p, title = "道途", subtitle = "决定主线倾向", accent = p.purple) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        creation.paths.forEach { path ->
                            SelectableRow(
                                selected = path.id == pathId,
                                accent = p.purple,
                                palette = p,
                                onClick = { pathId = path.id },
                                title = path.name,
                                desc = path.desc,
                                tags = if (path.goal.isNotBlank()) listOf("主线：" + path.goal.take(24)) else emptyList(),
                            )
                        }
                    }
                }
            }

            if (pack.attributes.isNotEmpty()) {
                NeonPanel(
                    p,
                    title = "六维属性",
                    subtitle = "总和 ${creation.statBudget} · 剩余 $remaining",
                    accent = p.accent,
                ) {
                    HintText(creation.budgetHint.ifBlank { "单项 ${creation.statMin}~${creation.statMax}，总和 ${creation.statBudget}。" }, p)
                    Spacer(Modifier.height(8.dp))
                    pack.attributes.forEach { attr ->
                        val v = attrs[attr.key] ?: creation.statMin
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(attr.label, Modifier.width(64.dp), style = MaterialTheme.typography.bodyMedium)
                            StepButton("−", p, enabled = v > creation.statMin) {
                                attrs = attrs.toMutableMap().also {
                                    it[attr.key] = (v - 1).coerceAtLeast(creation.statMin)
                                }
                            }
                            Text(
                                v.toString(),
                                Modifier.width(38.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.accentBright,
                            )
                            StepButton("＋", p, enabled = v < creation.statMax && remaining > 0) {
                                attrs = attrs.toMutableMap().also {
                                    it[attr.key] = (v + 1).coerceAtMost(creation.statMax)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(
                                Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(p.panelAlt)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth((v.toFloat() / creation.statMax).coerceIn(0f, 1f))
                                        .height(6.dp)
                                        .background(p.accent)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("随机分配", p) {
                            attrs = randomAttrs(pack, attrs, creation.statBudget, creation.statMin, creation.statMax)
                        }
                        GhostButton("重置", p) {
                            attrs = pack.attributes.associate { it.key to creation.statMin }.toMutableMap()
                        }
                    }
                }
            }

            if (creation.talents.isNotEmpty()) {
                NeonPanel(
                    p,
                    title = "天赋",
                    subtitle = "剩余 $talentLeft / ${creation.talentPoints}",
                    accent = p.gold,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        creation.talents.forEach { talent ->
                            val selected = talent.id in talents
                            val affordable = selected || talent.cost <= talentLeft
                            SelectableRow(
                                selected = selected,
                                accent = p.gold,
                                palette = p,
                                enabled = affordable,
                                onClick = {
                                    talents = if (selected) talents - talent.id else talents + talent.id
                                },
                                title = "${talent.name}  ·  ${talent.cost} 点",
                                desc = talent.desc,
                                tags = talent.mods.entries.map { (k, v) -> modLabel(pack, k, v) },
                            )
                        }
                    }
                }
            }

            if (pack.rules.isNotEmpty()) {
                NeonPanel(p, title = "世界规则速览", accent = p.danger) {
                    pack.rules.take(6).forEach { rule ->
                        Text("· $rule", style = MaterialTheme.typography.bodySmall, color = p.muted)
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(p.panel.copy(alpha = 0.96f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (remaining == 0) "属性点已分配完毕" else "还需分配 $remaining 点属性",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remaining == 0) p.green else p.gold,
                )
                HintText("出身与天赋自动结算。", p)
            }
            PrimaryButton("开始游戏", p, enabled = canStart, icon = Icons.Outlined.PlayArrow) {
                app.newGame(
                    pack,
                    CharacterSetup(
                        name = name,
                        codeName = codeName,
                        gender = gender,
                        age = age.toInt(),
                        appearance = appearance,
                        originId = originId,
                        pathId = pathId,
                        talentIds = talents.toList(),
                        attrs = attrs.toMap(),
                        note = note,
                    ),
                    providerId = providerId,
                    narrativeLength = narrativeLength,
                )
            }
        }
    }
}

private fun modLabel(pack: WorldPack, key: String, value: Int): String {
    val isMax = key.startsWith("max.")
    val raw = key.removePrefix("max.")
    val label = pack.stat(raw)?.label ?: pack.attr(raw)?.label ?: pack.resource(raw)?.label ?: raw
    val sign = if (value >= 0) "+$value" else "$value"
    return if (isMax) "上限$sign $label" else "$label $sign"
}

@Composable
private fun SelectableRow(
    selected: Boolean,
    accent: Color,
    palette: Palette,
    onClick: () -> Unit,
    title: String,
    desc: String,
    tags: List<String>,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(9.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.14f) else palette.panelAlt.copy(alpha = 0.5f))
            .border(1.dp, if (selected) accent else palette.border, shape)
            .clickable(enabled = enabled) { onClick() }
            .padding(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) accent else Color.Transparent)
                    .border(1.dp, if (selected) accent else palette.muted, RoundedCornerShape(6.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (enabled) palette.text else palette.muted,
            )
        }
        if (desc.isNotBlank()) {
            Text(
                desc,
                Modifier.padding(start = 20.dp, top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            FlowRow(
                Modifier.padding(start = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tags.forEach { Pill(it, accent, palette) }
            }
        }
    }
}

@Composable
private fun StepButton(text: String, palette: Palette, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (enabled) palette.panelAlt else palette.panelAlt.copy(alpha = 0.35f))
            .border(1.dp, if (enabled) palette.border else palette.border.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = if (enabled) palette.text else palette.muted)
    }
}

private fun randomAttrs(
    pack: WorldPack,
    current: Map<String, Int>,
    budget: Int,
    min: Int,
    max: Int,
): MutableMap<String, Int> {
    val keys = pack.attributes.map { it.key }
    if (keys.isEmpty()) return current.toMutableMap()
    val result = keys.associateWith { min }.toMutableMap()
    var left = budget - min * keys.size
    var guard = 0
    while (left > 0 && guard < 5000) {
        val k = keys.random()
        if (result[k]!! < max) {
            result[k] = result[k]!! + 1
            left--
        }
        guard++
    }
    return result
}

private val RANDOM_NAMES = listOf(
    "林澈", "沈夜", "苏晚", "江燃", "顾青", "白露", "陆沉", "叶知秋",
    "程雾", "唐野", "洛星河", "阮清", "谢临", "柯蓝", "黎安", "商陆",
    "温屿", "钟离", "云栖", "许昼",
)

private val RANDOM_CODENAMES = listOf(
    "灰烬", "零", "幽影", "夜莺", "铁锈", "回声", "白鸦", "断线",
    "微光", "深潜", "纸鸢", "无声", "渡鸦", "残响", "余温", "空明",
)

private val RANDOM_APPEARANCES = listOf(
    "黑发，左眼下有一道旧疤。",
    "银灰短发，义体纹路沿着颈侧延伸。",
    "瘦高，常穿一件洗旧的深色风衣。",
    "短发，眼神像长期没睡好。",
    "脸上有淡疤，笑起来时反而很明显。",
    "深色长发，指尖留着旧烧伤的痕迹。",
    "眉眼冷淡，袖口常沾着机油或药味。",
    "身形普通，混进人群就很难再找到。",
)
