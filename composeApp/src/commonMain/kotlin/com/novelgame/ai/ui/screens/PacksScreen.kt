package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.app.Screen
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.ui.components.ConfirmRow
import com.novelgame.ai.ui.components.DarkField
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.Modal
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.theme.DefaultPalette
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.Palette

@Composable
fun PacksScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    var importOpen by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var exportPack by remember { mutableStateOf<WorldPack?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "返回", p) { app.back() }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("世界包", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("JSON 驱动 · 任何题材都能接入", style = MaterialTheme.typography.labelSmall, color = p.muted)
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NeonHeader(p) {
                    PrimaryButton("导入 JSON", p, icon = Icons.Outlined.Add) {
                        importError = null
                        importText = ""
                        importOpen = true
                    }
                    GhostButton("新建世界包", p) {
                        app.navigate(Screen.PackEditor(null, NEW_PACK_TEMPLATE))
                    }
                }
            }
            items(app.packs, key = { it.id }) { pack ->
                PackRow(
                    pack = pack,
                    p = p,
                    onEdit = {
                        if (!pack.sealed) app.navigate(Screen.PackEditor(pack, app.packJson(pack)))
                    },
                    onExport = { if (!pack.sealed) exportPack = pack },
                    onDelete = { pendingDelete = pack.id },
                )
                if (pendingDelete == pack.id) {
                    ConfirmRow(
                        palette = p,
                        message = "删除世界包「${pack.name}」？自定义包可再次导入，内置包不会被真正删除。",
                        confirmText = "确认删除",
                        onConfirm = {
                            pendingDelete = null
                            app.deletePack(pack)
                        },
                        onCancel = { pendingDelete = null },
                    )
                }
            }
            item {
                HintText(
                    "世界包字段：theme / rules / opening / creation / stats / attributes / resources / npcs / places / lore / commands。完整说明见 docs/WORLDPACK.md。",
                    p,
                )
            }
        }
    }

    exportPack?.let { pack ->
        Modal("导出世界包", p, { exportPack = null }) {
            Text(
                "「${pack.name}」可以导出为普通 JSON，或加密后分享。加密包正文在系统文件中只保存密文，名称 / 作者等公开元信息仍可见；导入者可正常游玩，但界面不会提供查看与编辑入口。",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
            )
            Spacer(Modifier.height(10.dp))
            if (pack.sealed) {
                Text(
                    "这是加密导入的受保护世界包，不能重新导出明文。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.gold,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("复制明文 JSON", p) {
                        clipboard.setText(AnnotatedString(app.packJson(pack)))
                        app.notify("世界包 JSON 已复制")
                        exportPack = null
                    }
                    PrimaryButton("加密后复制", p) {
                        clipboard.setText(AnnotatedString(app.sealedPackJson(pack)))
                        app.notify("加密世界包已复制，可直接分享")
                        exportPack = null
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "注意：加密后请自己保留原始 JSON 源文件。导入加密包的应用只能游玩，不能查看、编辑或再次导出明文；" +
                        "客户端加密用于防止普通用户直接读取和改写，无法抵御专门逆向。",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.gold,
                )
            }
        }
    }

    if (importOpen) {
        Modal("导入世界包", p, { importOpen = false }) {
            Text(
                "粘贴明文世界包 JSON，或作者分享的加密世界包。保存后立即出现在列表，可直接开新游戏；加密包只能游玩，不能查看或编辑。",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
            )
            Spacer(Modifier.height(8.dp))
            DarkField(
                value = importText,
                onValueChange = { importText = it },
                label = "世界包 JSON",
                palette = p,
                singleLine = false,
                minLines = 8,
                maxLines = 12,
                monospace = true,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("从剪贴板粘贴", p) {
                    val clip = clipboard.getText()
                    if (clip != null) importText = clip.text
                }
            }
            importError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = p.danger)
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("导入", p, enabled = importText.isNotBlank()) {
                app.importPack(importText) { error ->
                    importError = error
                    if (error == null) importOpen = false
                }
            }
        }
    }
}

@Composable
private fun NeonHeader(p: Palette, actions: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.panel.copy(alpha = 0.9f))
            .border(1.dp, p.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        SectionLabel("扩展方式", p)
        Spacer(Modifier.height(6.dp))
        Text(
            "世界包 = 世界观规则 + 数值定义 + 创角素材 + NPC/地点/设定 + 快捷指令。客户端不写死任何题材；导入新包即可变成另一个游戏。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { actions() }
    }
}

@Composable
private fun PackRow(
    pack: WorldPack,
    p: Palette,

    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val app = LocalApp.current

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(p.panelAlt.copy(alpha = 0.65f))
            .border(1.dp, p.border, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pack.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (pack.sealed) {
                Pill("加密保护", p.gold, p)
            } else {
                IconAction(Icons.Outlined.Edit, "编辑 ${pack.name}", p, onClick = onEdit)
                IconAction(Icons.Outlined.ContentCopy, "导出 ${pack.name} JSON", p, onClick = onExport)
            }
            IconAction(Icons.Outlined.DeleteOutline, "删除 ${pack.name}", p, tint = p.danger, onClick = onDelete)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "${pack.genre.ifBlank { "世界" }} · ${pack.creation.origins.size} 出身 · ${pack.npcs.size} NPC · " +
                "作者 ${pack.author} · v${pack.version}",
            style = MaterialTheme.typography.labelSmall,
            color = p.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (pack.tagline.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                pack.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "${pack.stats.size} 状态 / ${pack.attributes.size} 属性 / ${pack.places.size} 地点",
            style = MaterialTheme.typography.labelSmall,
            color = p.muted,
        )
    }
}

private const val NEW_PACK_TEMPLATE = """
{
  "schema": 1,
  "id": "my-world",
  "name": "我的世界",
  "subtitle": "",
  "author": "你",
  "version": "1.0",
  "genre": "自定义",
  "tagline": "一句话介绍这个世界",
  "theme": {
    "bg": "#0B0E13",
    "panel": "#0F151E",
    "accent": "#4A7C8E",
    "accentBright": "#7FE0D4"
  },
  "rules": [
    "每回合只推进一个事件节点，然后等待玩家行动。",
    "不替玩家做决定；重大事件只以选项出现。",
    "世界残酷，死亡不可逆，不暗中放水。"
  ],
  "mainlineDeviation": 30,
  "sublineDeviation": 40,
  "mainlines": [
    {
      "id": "main-1",
      "title": "主线标题",
      "summary": "这条主线的大致走向与玩家目标。",
      "stages": ["开端", "转折", "终局"],
      "deviation": 30,
      "note": "可选的补充说明"
    }
  ],
  "opening": {
    "time": "第一日",
    "scene": "未知之地",
    "narr": "你在陌生的地方醒来。四周很安静，只有风穿过废墟。",
    "options": [
      {"kind": "safe", "text": "先观察四周"},
      {"kind": "risk", "text": "向废墟深处走去"}
    ]
  },
  "creation": {
    "genders": ["男", "女", "自定义"],
    "ageMin": 16,
    "ageMax": 60,
    "ageDefault": 24,
    "statBudget": 60,
    "statMin": 1,
    "statMax": 15,
    "talentPoints": 5,
    "origins": [
      {"id": "o1", "name": "出身一", "desc": "描述这个出身。", "mods": {"str": 1}},
      {"id": "o2", "name": "出身二", "desc": "描述这个出身。", "mods": {"int": 1}}
    ],
    "paths": [
      {"id": "p1", "name": "道途一", "desc": "你想做什么。", "goal": "一条可推进的主线目标。"}
    ],
    "talents": [
      {"id": "t1", "name": "天赋一", "desc": "效果说明。", "mods": {"luk": 1}}
    ]
  },
  "stats": [
    {"key": "hp", "label": "生命", "start": 100, "max": 100, "color": "#C05F55", "fatalAtZero": true},
    {"key": "energy", "label": "能量", "start": 100, "max": 100, "color": "#5E8FAE"},
    {"key": "sanity", "label": "理智", "start": 100, "max": 100, "color": "#7FA8C9", "highIsBad": true, "fatalAtZero": true}
  ],
  "attributes": [
    {"key": "str", "label": "力量"},
    {"key": "agi", "label": "敏捷"},
    {"key": "int", "label": "智力"},
    {"key": "wil", "label": "意志"},
    {"key": "cha", "label": "魅力"},
    {"key": "luk", "label": "幸运"}
  ],
  "resources": [
    {"key": "gold", "label": "金币", "start": 0, "color": "#C9A45C", "allowNegative": true}
  ],
  "conditions": ["受伤", "中毒", "疲惫"],
  "startingItems": ["旧手电"],
  "commands": [
    {"label": "面板", "action": "local:status"},
    {"label": "背包", "action": "local:inventory"},
    {"label": "关系", "action": "local:relations"},
    {"label": "地图", "action": "local:map"},
    {"label": "存档", "action": "local:saves"},
    {"label": "帮助", "action": "local:help"}
  ],
  "npcs": [
    {
      "id": "n1",
      "name": "某人",
      "role": "身份",
      "desc": "一句话描述。",
      "likes": "喜欢什么",
      "personality": "冷静、守诺，讨厌背叛",
      "background": "这个人物过去的经历与来历。",
      "storyline": "个人故事线：初遇 → 试探 → 共同目标 → 结局分支。",
      "deviation": 40
    }
  ],
  "places": [
    {"id": "pl1", "name": "起点", "level": "安全", "desc": "你醒来的地方。", "danger": 1}
  ],
  "lore": [
    {"keys": ["废墟", "世界"], "text": "关于这个世界的一段设定，只在命中关键词时注入上下文。"}
  ]
}
"""
