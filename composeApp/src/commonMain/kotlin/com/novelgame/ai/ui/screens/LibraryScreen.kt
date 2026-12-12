package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.app.Screen
import com.novelgame.ai.core.model.SaveMeta
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.formatDate
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.NeonPanel
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.theme.DefaultPalette
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.Palette
import com.novelgame.ai.ui.theme.palette

@Composable
fun LibraryScreen() {
    val app = LocalApp.current
    val base = LocalPalette.current
    val packs = app.packs
    val saves = app.saves
    val activePalette = base

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val compactCards = maxWidth < 620.dp
    Column(Modifier.fillMaxSize()) {
        LibraryHeader(activePalette)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(300.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!app.settings.acceptedLocalOnly) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OnboardingCard(activePalette) { app.dismissOnboarding() }
                }
            }

            if (app.settings.active()?.apiKey.isNullOrBlank() &&
                app.settings.active()?.baseUrl?.contains("localhost") != true
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NeonPanel(
                        palette = activePalette,
                        accent = activePalette.gold,
                        title = "还差一步：配置 AI",
                        subtitle = "API Key 只保存在本机",
                    ) {
                        Text(
                            "平台不内置模型。填入你自己的 API（DeepSeek、Kimi、智谱、硅基流动、OpenAI 兼容服务或本地 Ollama）即可开始。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("打开设置", activePalette) { app.navigate(Screen.Settings) }
                    }
                }
            }

            if (saves.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        SectionLabel("继续冒险", activePalette)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(saves.size) { index ->
                                val meta = saves[index]
                                SaveCard(meta, activePalette) { app.openGame(meta.id) }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel("世界包", activePalette, Modifier.weight(1f))
                    GhostButton("管理 / 导入", activePalette, icon = Icons.Outlined.Add) { app.navigate(Screen.Packs) }
                }
            }

            items(packs, key = { it.id }) { pack ->
                WorldPackCard(pack, activePalette, compactCards) {
                    app.navigate(Screen.NewGame(pack))
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 12.dp)) {
                    HintText(
                        "本地优先：存档与对话只写入本机数据库；可选同步到你自己的 WebDAV / S3。平台不收集任何内容。",
                        activePalette,
                    )
                    Spacer(Modifier.height(4.dp))
                    HintText(
                        "客户端 ${app.platformLabel()} · 桌面与手机端均为原生 Skia 渲染，不使用浏览器内核。",
                        activePalette,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun LibraryHeader(palette: Palette) {
    val app = LocalApp.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 620.dp
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "叙界",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                        )
                        if (!compact) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "XUJIE · AI NARRATIVE ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentBright,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                    Text(
                        if (compact) "AI 文字游戏 · 本地优先"
                        else "AI 文字游戏平台 · 三端同构 · 本地优先 · 省 Token",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 2,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconAction(Icons.Outlined.AutoStories, "世界包管理", palette) { app.navigate(Screen.Packs) }
                    IconAction(Icons.Outlined.Settings, "设置", palette) { app.navigate(Screen.Settings) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.accent.copy(alpha = 0.7f), palette.border.copy(alpha = 0.2f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

@Composable
private fun OnboardingCard(palette: Palette, dismiss: () -> Unit) {
    val app = LocalApp.current
    NeonPanel(
        palette = palette,
        title = "欢迎来到叙界",
        subtitle = "先读 30 秒",
        accent = palette.accentBright,
    ) {
        Text(
            "这是一个由你自己的 AI 驱动的文字游戏平台。界面、状态卡、选项按钮全部由客户端本地渲染，模型每回合只返回一小段结构化 JSON，因此比让 AI 手写整套 LaTeX 面板节省大量 Token。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "· 世界包可扩展：赛博、仙侠、克苏鲁、宫斗都能用同一引擎\n" +
                "· 对话只存本机，或同步到你自己的 WebDAV / S3\n" +
                "· 桌面与手机端不使用 Electron / WebView",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("开始使用", palette, onClick = dismiss)
            GhostButton("前往设置", palette) {
                app.navigate(Screen.Settings)
            }
        }
    }
}

@Composable
private fun WorldPackCard(
    pack: WorldPack,
    base: Palette,
    compact: Boolean,
    onNewGame: () -> Unit,
) {
    val app = LocalApp.current
    val p = LocalPalette.current
        val shape = RoundedCornerShape(12.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(base.panel.copy(alpha = 0.9f))
                .border(1.dp, p.accent.copy(alpha = 0.35f), shape)
                .clickable { onNewGame() }
        ) {
            if (compact) {
                Row(Modifier.fillMaxWidth().height(112.dp)) {
                    Box(
                        Modifier
                            .width(74.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.linearGradient(
                                    listOf(p.accent.copy(alpha = 0.6f), p.bg, base.panel)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            pack.name.take(1),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.accentBright.copy(alpha = 0.8f),
                        )
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().padding(9.dp)) {
                        Text(
                            pack.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (pack.tagline.isNotBlank()) {
                            Text(
                                pack.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = base.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${pack.genre.ifBlank { "世界" }} · ${pack.creation.origins.size} 出身 · ${pack.npcs.size} NPC",
                                style = MaterialTheme.typography.labelSmall,
                                color = base.muted,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            GhostButton("编辑", base, icon = Icons.Outlined.Edit) {
                                app.navigate(Screen.PackEditor(pack, app.packJson(pack)))
                            }
                            PrimaryButton("新游戏", base, icon = Icons.Outlined.PlayArrow, onClick = onNewGame)
                        }
                    }
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(p.accent.copy(alpha = 0.55f), p.bg, base.panel)
                            )
                        )
                ) {
                    Text(
                        pack.name.take(1),
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.accentBright.copy(alpha = 0.22f),
                    )
                    Column(Modifier.align(Alignment.BottomStart).padding(11.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (pack.genre.isNotBlank()) Pill(pack.genre, p.accentBright, base)
                            if (pack.subtitle.isNotBlank()) Pill(pack.subtitle, p.accent, base)
                        }
                    }
                }
                Column(Modifier.padding(11.dp)) {
                    Text(
                        pack.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pack.tagline.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            pack.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = base.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "作者 ${pack.author} · ${pack.creation.origins.size} 出身 · ${pack.npcs.size} NPC",
                            style = MaterialTheme.typography.labelSmall,
                            color = base.muted,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        GhostButton("编辑", base) {
                            app.navigate(Screen.PackEditor(pack, app.packJson(pack)))
                        }
                        PrimaryButton("新游戏", base, onClick = onNewGame)
                    }
                }
            }
        }
}

@Composable
private fun SaveCard(meta: SaveMeta, palette: Palette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .widthIn(min = 220.dp, max = 260.dp)
            .clip(shape)
            .background(palette.panelAlt.copy(alpha = 0.9f))
            .border(1.dp, palette.border, shape)
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                meta.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (meta.finished) Pill("已完结", palette.danger, palette)
        }
        Spacer(Modifier.height(4.dp))
        Text(meta.packName, style = MaterialTheme.typography.bodySmall, color = palette.muted, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("${meta.turnCount} 回合", palette.accent, palette)
            Spacer(Modifier.width(8.dp))
            Text(formatDate(meta.updatedAt), style = MaterialTheme.typography.labelSmall, color = palette.muted)
        }
    }
}
