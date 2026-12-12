package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.core.util.formatDate
import com.novelgame.ai.ui.components.ConfirmRow
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.theme.DefaultPalette
import com.novelgame.ai.ui.theme.LocalPalette

@Composable
fun SavesScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "返回", p) { app.back() }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("存档", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${app.saves.size} 个本地存档", style = MaterialTheme.typography.labelSmall, color = p.muted)
            }
            PrimaryButton("返回主界面", p, icon = Icons.Outlined.Home) { app.navigate(com.novelgame.ai.app.Screen.Library) }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (app.saves.isEmpty()) {
                item { HintText("还没有存档。选一个世界包开始新游戏吧。", p) }
            }
            items(app.saves, key = { it.id }) { meta ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(p.panelAlt.copy(alpha = 0.7f))
                        .border(1.dp, p.border, RoundedCornerShape(11.dp))
                        .clickable { app.openGame(meta.id) }
                        .padding(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(meta.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "${meta.packName} · ${meta.turnCount} 回合 · 更新于 ${formatDate(meta.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted,
                            )
                        }
                        if (meta.finished) Pill("已完结", p.danger, p)
                        if (meta.packId.isNotBlank()) Pill(meta.packId, p.accent, p)
                        Spacer(Modifier.width(8.dp))
                        GhostButton("继续", p) { app.openGame(meta.id) }
                        GhostButton("删除", p) { pendingDelete = meta.id }
                    }
                    if (pendingDelete == meta.id) {
                        Spacer(Modifier.height(10.dp))
                        ConfirmRow(
                            palette = p,
                            message = "删除存档「${meta.title}」？此操作不可撤销。",
                            confirmText = "确认删除",
                            onConfirm = {
                                pendingDelete = null
                                app.deleteSave(meta.id)
                            },
                            onCancel = { pendingDelete = null },
                        )
                    }
                }
            }
        }
    }
}
