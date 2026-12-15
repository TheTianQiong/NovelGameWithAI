package com.novelgame.ai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelgame.ai.app.GameSession
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.app.Screen
import com.novelgame.ai.core.model.ChartSeries
import com.novelgame.ai.core.model.GameOption
import com.novelgame.ai.core.model.GameTurn
import com.novelgame.ai.core.model.NarrativeLengths
import com.novelgame.ai.core.model.NpcState
import com.novelgame.ai.core.model.QuickAction
import com.novelgame.ai.core.model.TurnChart
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.formatDate
import com.novelgame.ai.core.util.nowMillis
import com.novelgame.ai.ui.components.ChartBody
import com.novelgame.ai.ui.components.ConfirmRow
import com.novelgame.ai.ui.components.DarkField
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.IconPrimary
import com.novelgame.ai.ui.components.Modal
import com.novelgame.ai.ui.components.NeonPanel
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.components.ProviderPicker
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.components.StatBar
import com.novelgame.ai.ui.theme.LocalAppFont
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.Palette
import com.novelgame.ai.ui.theme.parseColor
import com.novelgame.ai.ui.theme.palette
import kotlinx.coroutines.launch

private enum class GameModal { Status, Characters, Quests, Inventory, Relations, Map, Saves, Ai, Narrative, Help, Menu }

@Composable
fun GameScreen() {
    val app = LocalApp.current
    val session = app.session
    if (session == null) {
        LaunchedEffect(Unit) { app.navigate(Screen.Library) }
        return
    }
    val pack = session.pack
    val p = LocalPalette.current
    var modal by remember { mutableStateOf<GameModal?>(null) }
    var usageTurn by remember { mutableStateOf<GameTurn?>(null) }
    var usageOverview by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(session) {
        session.startIfNeeded()
        session.prewarmIfNeeded()
    }

    val itemCount = (if (session.showOpening) 1 else 0) +
        session.save.turns.size +
        (if (session.busy) 1 else 0) +
        (if (session.error != null) 1 else 0) +
        (if (session.ending != null) 1 else 0)
    val horizontal = app.settings.historyLayout == "horizontal"
    LaunchedEffect(itemCount, horizontal) {
        if (!horizontal && itemCount > 0) {
            runCatching {
                listState.scrollToItem(itemCount - 1)
                // 最后一个回合卡片可能高于视口，继续滚到底，保证选项按钮可见
                listState.scrollBy(100_000f)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 1000.dp
        val dock = app.settings.panelDock
        val side = when (dock) {
            "left" -> "left"
            "right" -> "right"
            "auto" -> if (wide) "right" else null
            else -> null
        }
        val strip = when (dock) {
            "top" -> "top"
            "bottom" -> "bottom"
            else -> null
        }
        Column(Modifier.fillMaxSize()) {
            GameTopBar(
                session = session,
                p = p,
                onBack = { app.back() },
                onMenu = { modal = GameModal.Menu },
                onUsage = { usageOverview = true },
                showUsagePill = wide,
            )
            if (!wide) {
                CompactUsageStrip(session.save.usage, p) { usageOverview = true }
            }
            if (side != null) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (side == "left") {
                        if (wide) {
                            GameSidebar(session, p, left = true)
                        } else {
                            GameInfoRail(session, p) { modal = it }
                        }
                    }
                    GameFeedPane(
                        session, p, listState, horizontal, Modifier.weight(1f),
                        onOpen = { modal = it },
                        onShowUsage = { usageTurn = it },
                    )
                    if (side == "right") {
                        if (wide) {
                            GameSidebar(session, p, left = false)
                        } else {
                            GameInfoRail(session, p) { modal = it }
                        }
                    }
                }
            } else {
                if (strip == "top") GameInfoStrip(session, p) { modal = it }
                GameFeedPane(
                    session, p, listState, horizontal, Modifier.weight(1f),
                    onOpen = { modal = it },
                    onShowUsage = { usageTurn = it },
                )
                if (strip == "bottom") GameInfoStrip(session, p) { modal = it }
            }
            GameInputBar(session, pack, p) { modal = it }
        }
    }

    modal?.let { m ->
        GameModalHost(
            modal = m,
            session = session,
            pack = pack,
            p = p,
            onClose = { modal = null },
            onSwitch = { modal = it },
        )
    }

    usageTurn?.let { turn ->
        TurnUsageModal(turn, p) { usageTurn = null }
    }
    if (usageOverview) {
        UsageOverviewModal(session.save.usage, session.save.turns, p) { usageOverview = false }
    }
}

@Composable
private fun TurnUsageModal(
    turn: GameTurn,
    p: Palette,
    onClose: () -> Unit,
) {
    Modal("第 ${turn.id} 回合 · Token 详情", p, onClose) {
        UsageRow("输入 Prompt", "${turn.promptTokens} tok", p)
        UsageRow("输出 Completion", "${turn.completionTokens} tok", p)
        UsageRow("本回合合计", "${turn.totalTokens} tok", p)
        UsageRow(
            "缓存命中",
            if (turn.cacheInputTokens != null) "${turn.cachedTokens ?: 0} / ${turn.cacheInputTokens} tok" else "服务商未上报",
            p,
        )
        UsageRow("缓存命中率", turn.cacheRate?.let { "$it%" } ?: "—", p)
        UsageRow("时间", formatDate(turn.ts), p)
        if (turn.totalTokens > 0) {
            Spacer(Modifier.height(10.dp))
            ChartBody(
                TurnChart(
                    kind = "bar",
                    title = "本回合 Token",
                    categories = listOf("输入", "输出"),
                    series = listOf(
                        ChartSeries("Token", listOf(turn.promptTokens.toDouble(), turn.completionTokens.toDouble()))
                    ),
                    unit = "tok",
                ),
                p,
                compact = true,
            )
        }
        Spacer(Modifier.height(8.dp))
        HintText("缓存统计来自服务商返回的 usage；部分 OpenAI 兼容服务不会返回缓存字段，因此显示为未上报。", p)
    }
}

@Composable
private fun UsageOverviewModal(
    usage: com.novelgame.ai.core.model.Usage,
    turns: List<GameTurn>,
    p: Palette,
    onClose: () -> Unit,
) {
    Modal("本局 Token 用量", p, onClose) {
        UsageRow("总 Token", "${usage.totalTokens} tok", p)
        UsageRow("输入 Prompt", "${usage.promptTokens} tok", p)
        UsageRow("输出 Completion", "${usage.completionTokens} tok", p)
        UsageRow("缓存命中", if (usage.cacheInputTokens > 0) "${usage.cachedTokens} tok" else "未上报", p)
        UsageRow("可缓存输入", if (usage.cacheInputTokens > 0) "${usage.cacheInputTokens} tok" else "—", p)
        UsageRow("缓存命中率", usage.cacheRate?.let { "$it%" } ?: "—", p)
        UsageRow("调用次数", "${usage.calls} 次", p)
        UsageRow("回合数", "${turns.size} 回合", p)
        UsageRow("估算节省", "${usage.savedEstimate} tok", p)
        Spacer(Modifier.height(10.dp))
        TokenCharts(turns, usage, p)
        Spacer(Modifier.height(8.dp))
        HintText("缓存命中率 = 缓存命中 Token / 可缓存输入 Token。每个回合卡片右上角的用量文字可点击查看该回合明细。", p)
    }
}

@Composable
private fun GameFeedPane(
    session: GameSession,
    p: Palette,
    listState: androidx.compose.foundation.lazy.LazyListState,
    horizontal: Boolean,
    modifier: Modifier,
    onOpen: (GameModal) -> Unit,
    onShowUsage: (GameTurn) -> Unit,
) {
    if (horizontal) {
        HorizontalGameFeed(session, p, modifier, onOpen = onOpen, onShowUsage = onShowUsage)
    } else {
        GameFeed(session, p, listState, modifier, onOpen = onOpen, onShowUsage = onShowUsage)
    }
}

@Composable
private fun GameSidebar(session: GameSession, p: Palette, left: Boolean) {
    Column(
        Modifier
            .width(320.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(
                start = if (left) 12.dp else 0.dp,
                end = if (left) 0.dp else 12.dp,
                top = 2.dp,
                bottom = 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatusCard(session.pack, session.state, p)
        RelationsPanel(session.pack, session.state, p)
        InventoryPanel(session.state, p)
        SessionStatsPanel(p, session.save.turns, session.save.usage)
    }
}

@Composable
private fun GameInfoStrip(session: GameSession, p: Palette, onOpen: (GameModal) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.panel.copy(alpha = 0.9f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Place, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Column(Modifier.weight(1f)) {
            Text(
                session.state.location.ifBlank { "未知之地" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                session.state.timeLabel.ifBlank { "时间未定" },
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        session.pack.stats.take(2).forEach { def ->
            Text(
                "${def.label.take(2)} ${session.state.values[def.key] ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                color = parseColor(def.color, p.accentBright),
            )
            Spacer(Modifier.width(5.dp))
        }
        IconAction(Icons.Outlined.Person, "状态", p) { onOpen(GameModal.Status) }
        IconAction(Icons.Outlined.Checklist, "任务", p) { onOpen(GameModal.Quests) }
        IconAction(Icons.Outlined.Map, "地图", p) { onOpen(GameModal.Map) }
    }
}

@Composable
private fun GameInfoRail(session: GameSession, p: Palette, onOpen: (GameModal) -> Unit) {
    Column(
        Modifier
            .width(50.dp)
            .fillMaxHeight()
            .background(p.panel.copy(alpha = 0.8f))
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconAction(Icons.Outlined.Person, "状态", p) { onOpen(GameModal.Status) }
        IconAction(Icons.Outlined.Checklist, "任务", p) { onOpen(GameModal.Quests) }
        IconAction(Icons.Outlined.Map, "地图", p) { onOpen(GameModal.Map) }
        Spacer(Modifier.weight(1f))
        session.pack.stats.take(2).forEach { def ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(def.label.take(1), style = MaterialTheme.typography.labelSmall, color = p.muted)
                Text(
                    (session.state.values[def.key] ?: 0).toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = parseColor(def.color, p.accentBright),
                )
            }
        }
    }
}

@Composable
private fun UsageRow(label: String, value: String, p: Palette) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = p.text)
    }
}

@Composable
private fun GameTopBar(
    session: GameSession,
    p: Palette,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onUsage: () -> Unit,
    showUsagePill: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.panel.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "返回", p, onClick = onBack)
        Spacer(Modifier.width(2.dp))
        Column(Modifier.weight(1f)) {
            Text(
                session.pack.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                session.state.timeLabel.ifBlank { "时间未定" } + " · " + session.state.location.ifBlank { "未知之地" },
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showUsagePill) {
            val usage = session.save.usage
            val rate = usage.cacheRate?.let { "$it%" } ?: "—"
            val hit = if (usage.cacheInputTokens > 0) formatTokens(usage.cachedTokens) else "—"
            Pill(
                "总 ${formatTokens(usage.totalTokens)} · 命中 $hit · $rate",
                p.green,
                p,
                onClick = onUsage,
            )
            Spacer(Modifier.width(6.dp))
        }
        IconAction(Icons.Outlined.MoreVert, "菜单", p, onClick = onMenu)
    }
}

@Composable
private fun CompactUsageStrip(
    usage: com.novelgame.ai.core.model.Usage,
    p: Palette,
    onUsage: () -> Unit,
) {
    val rate = usage.cacheRate?.let { "$it%" } ?: "—"
    val hit = if (usage.cacheInputTokens > 0) formatTokens(usage.cachedTokens) else "—"
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.panel.copy(alpha = 0.5f))
            .clickable { onUsage() }
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(p.green)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            "总 ${formatTokens(usage.totalTokens)} tok · 缓存命中 $hit · $rate · ${usage.calls} 次",
            style = MaterialTheme.typography.labelSmall,
            color = p.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = "Token 用量详情",
            tint = p.accentBright,
            modifier = Modifier.size(15.dp),
        )
    }
}

private data class ReaderPage(val key: String, val kind: String, val turn: GameTurn? = null)

private fun panelAccent(kind: String?, p: Palette): Color = when (kind) {
    "combat" -> p.danger
    "hack" -> p.purple
    "market" -> p.gold
    "relation" -> p.pink
    "explore" -> p.green
    else -> p.accent
}


/**
 * 横向翻页阅读：一次只显示一个已发生回合，左右滑动或点箭头切换。
 * 用户正在翻看旧回合时不会被新回合强行拉走；只有停留在末页时才自动跟进。
 */
@Composable
private fun HorizontalGameFeed(
    session: GameSession,
    p: Palette,
    modifier: Modifier,
    onOpen: (GameModal) -> Unit,
    onShowUsage: (GameTurn) -> Unit,
) {
    val pages = buildList {
        if (session.showOpening) add(ReaderPage("opening", "opening"))
        session.save.turns.forEach { add(ReaderPage("turn-${it.id}", "turn", it)) }
        if (session.busy) add(ReaderPage("busy", "busy"))
        if (session.error != null) add(ReaderPage("error", "error"))
        if (session.ending != null) add(ReaderPage("ending", "ending"))
    }
    if (pages.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("等待开局…", style = MaterialTheme.typography.bodySmall, color = p.muted)
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = pages.lastIndex) { pages.size }
    val scope = rememberCoroutineScope()
    var lastCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(pages.size) {
        val last = pages.lastIndex
        if (pagerState.currentPage > last) {
            pagerState.scrollToPage(last)
        } else if (pages.size > lastCount && pagerState.currentPage >= lastCount - 1) {
            // 新回合直接落位，避免流式开始时跨越动画造成卡顿
            pagerState.scrollToPage(last)
        }
        lastCount = pages.size
    }

    Column(modifier.fillMaxHeight()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("已读剧情", style = MaterialTheme.typography.labelSmall, color = p.muted)
            Spacer(Modifier.width(8.dp))
            Text(
                "${pagerState.currentPage + 1} / ${pages.size}",
                style = MaterialTheme.typography.labelSmall,
                color = p.accentBright,
            )
            Spacer(Modifier.weight(1f))
            if (pagerState.currentPage < pages.lastIndex) {
                ReaderNav("最新", true, p) {
                    scope.launch { pagerState.animateScrollToPage(pages.lastIndex) }
                }
            }
            IconAction(
                Icons.Outlined.ChevronLeft,
                "上一轮",
                p,
                enabled = pagerState.currentPage > 0,
            ) {
                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
            }
            IconAction(
                Icons.Outlined.ChevronRight,
                "下一轮",
                p,
                enabled = pagerState.currentPage < pages.lastIndex,
            ) {
                scope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pages.lastIndex))
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            pageSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 12.dp),
            beyondViewportPageCount = 1,
            key = { index -> pages.getOrNull(index)?.key ?: index },
        ) { index ->
            val page = pages.getOrNull(index) ?: return@HorizontalPager
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
            ) {
                when (page.kind) {
                    "opening" -> OpeningCard(session, session.pack, p)
                    "turn" -> {
                        val turn = page.turn ?: return@Column
                        val turnIndex = session.save.turns.indexOfFirst { it.id == turn.id }
                        TurnBlock(
                            session = session,
                            turn = turn,
                            p = p,
                            isLast = turn.id == session.save.turns.lastOrNull()?.id &&
                                !session.busy && session.ending == null,
                            nextAction = session.save.turns.getOrNull(turnIndex + 1)?.player,
                            showDebug = session.app.settings.showProtocolDebug,
                            onShowUsage = onShowUsage,
                        )
                    }
                    "busy" -> StreamingCard(session, p)
                    "error" -> ErrorCard(
                        message = session.error ?: "请求失败",
                        p = p,
                        onRetry = { session.retry() },
                        onSettings = { session.app.navigate(Screen.Settings) },
                    )
                    "ending" -> EndingCard(
                        ending = session.ending ?: "",
                        p = p,
                        onLoad = { onOpen(GameModal.Saves) },
                        onLibrary = { session.app.abandonSession() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderNav(text: String, enabled: Boolean, p: Palette, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (enabled) p.accentBright else p.muted.copy(alpha = 0.4f),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 7.dp, vertical = 4.dp),
    )
}

@Composable
private fun GameFeed(
    session: GameSession,
    p: Palette,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
    onOpen: (GameModal) -> Unit,
    onShowUsage: (GameTurn) -> Unit,
) {
    val pack = session.pack
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxHeight(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (session.showOpening) {
            item(key = "opening") {
                OpeningCard(session, pack, p)
            }
        }
        itemsIndexed(session.save.turns, key = { _, turn -> turn.id }) { index, turn ->
            TurnBlock(
                session = session,
                turn = turn,
                p = p,
                isLast = index == session.save.turns.lastIndex && !session.busy && session.ending == null,
                nextAction = session.save.turns.getOrNull(index + 1)?.player,
                showDebug = session.app.settings.showProtocolDebug,
                onShowUsage = onShowUsage,
            )
        }
        if (session.busy) {
            item(key = "streaming") { StreamingCard(session, p) }
        }
        val err = session.error
        if (err != null) {
            item(key = "error") {
                ErrorCard(
                    message = err,
                    p = p,
                    onRetry = { session.retry() },
                    onSettings = { session.app.navigate(Screen.Settings) },
                )
            }
        }
        val ending = session.ending
        if (ending != null) {
            item(key = "ending") {
                EndingCard(
                    ending = ending,
                    p = p,
                    onLoad = { onOpen(GameModal.Saves) },
                    onLibrary = { session.app.abandonSession() },
                )
            }
        }
    }
}

@Composable
private fun OpeningCard(session: GameSession, pack: WorldPack, p: Palette) {
    val op = pack.opening ?: return
    NeonPanel(
        palette = p,
        title = "序章",
        subtitle = op.time,
        accent = p.accentBright,
    ) {
        if (op.scene.isNotBlank()) {
            HintText(op.scene, p)
            Spacer(Modifier.height(6.dp))
        }
        Text(op.narr, style = MaterialTheme.typography.bodyLarge)
        if (op.options.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            if (session.busy) {
                HintText("已提交，正在推演……", p)
            } else {
                SectionLabel("你打算", p)
                Spacer(Modifier.height(8.dp))
                op.options.forEach { o ->
                    OptionRow(
                        option = GameOption(o.kind, o.text, o.prompt),
                        p = p,
                        enabled = true,
                        onClick = { session.submit(o.prompt?.takeIf { it.isNotBlank() } ?: o.text) },
                    )
                    Spacer(Modifier.height(6.dp))
                }
                HintText("也可以直接在下方输入任何行动。", p)
            }
        }
    }
}

@Composable
private fun TurnBlock(
    session: GameSession,
    turn: GameTurn,
    p: Palette,
    isLast: Boolean,
    nextAction: String?,
    showDebug: Boolean,
    onShowUsage: (GameTurn) -> Unit,
) {
    val resp = turn.response
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 3.dp))
                    .background(p.blue.copy(alpha = 0.14f))
                    .border(1.dp, p.blue.copy(alpha = 0.35f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 3.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(turn.player, style = MaterialTheme.typography.bodyMedium, color = p.text)
            }
        }
        Spacer(Modifier.height(7.dp))
        val accent = panelAccent(resp?.panel, p)
        var debug by remember(turn.id) { mutableStateOf(false) }
        NeonPanel(
            palette = p,
            accent = accent,
            title = listOfNotNull(
                resp?.time ?: session.state.timeLabel.takeIf { it.isNotBlank() },
                resp?.scene ?: session.state.location.takeIf { it.isNotBlank() },
            ).joinToString(" · ").ifBlank { "第 ${turn.id} 回合" },
            subtitle = buildString {
                append(turn.promptTokens).append('→').append(turn.completionTokens).append(" tok")
                turn.cacheRate?.let { append(" · 缓存 ").append(it).append('%') }
                append(" ›")
            },
            subtitleOnClick = { onShowUsage(turn) },
        ) {
            Text(
                resp?.narr ?: turn.raw.ifBlank { "……" },
                style = MaterialTheme.typography.bodyLarge,
            )
            val info = resp?.info.orEmpty()
            if (info.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                info.forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("·", color = accent, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text(line, style = MaterialTheme.typography.bodySmall, color = accent)
                    }
                }
            }
            val logs = turn.logs
            if (logs.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    logs.take(8).forEach { log ->
                        Pill(log, p.muted, p)
                    }
                }
            }
            val charts = resp?.charts.orEmpty()
            if (charts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                charts.forEach { chart ->
                    SectionLabel(chart.title.ifBlank { "图表" }, p)
                    if (chart.note.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        HintText(chart.note, p)
                    }
                    Spacer(Modifier.height(4.dp))
                    ChartBody(chart, p, compact = true)
                    Spacer(Modifier.height(8.dp))
                }
            }
            val options = resp?.options.orEmpty()
            if (isLast && options.isNotEmpty()) {
                Spacer(Modifier.height(9.dp))
                SectionLabel("选择", p)
                Spacer(Modifier.height(6.dp))
                options.forEach { o ->
                    OptionRow(o, p, enabled = session.canAct()) {
                        session.submit(o.prompt?.takeIf { it.isNotBlank() } ?: o.text)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                HintText("选项只是快捷方式；你也可以自由输入任何行动。", p)
            }
            if (showDebug && turn.raw.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                GhostButton(if (debug) "收起协议原文" else "查看协议原文", p) { debug = !debug }
                if (debug) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        turn.raw,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalAppFont.current, fontSize = 11.sp),
                        color = p.muted,
                    )
                }
            }
        }
        if (nextAction != null) {
            val options = resp?.options.orEmpty()
            if (options.isNotEmpty() || nextAction.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                ChosenActions(options, nextAction, p)
            }
        }
    }
}

@Composable
private fun ChosenActions(options: List<GameOption>, action: String, p: Palette) {
    val query = action.trim()
    val selected = options.firstOrNull {
        it.text.trim() == query || it.prompt?.trim() == query
    }
    val isCustom = selected == null && query.isNotBlank()

    SectionLabel(if (isCustom) "本轮行动（自定义）" else "本轮选择", p)
    Spacer(Modifier.height(5.dp))

    if (isCustom) {
        val accent = p.accentBright
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                query,
                style = MaterialTheme.typography.bodySmall,
                color = p.text,
                modifier = Modifier.weight(1f),
                maxLines = 2,
            )
            Icon(Icons.Outlined.Check, contentDescription = "已执行", tint = accent, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.height(5.dp))
    }

    options.forEach { option ->
        val isSelected = selected != null && option == selected
        val color = p.kindColor(option.kind)
        val alpha = if (isSelected) 1f else 0.42f
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) color.copy(alpha = 0.12f) else p.panelAlt.copy(alpha = 0.22f))
                .border(
                    1.dp,
                    if (isSelected) color.copy(alpha = 0.55f) else p.border.copy(alpha = 0.35f),
                    RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(p.kindLabel(option.kind), if (isSelected) color else p.muted, p)
            Spacer(Modifier.width(8.dp))
            Text(
                option.text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) p.text else p.muted.copy(alpha = alpha),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isSelected) {
                Icon(Icons.Outlined.Check, contentDescription = "已选", tint = color, modifier = Modifier.size(15.dp))
            } else {
                Text("未选", style = MaterialTheme.typography.labelSmall, color = p.muted.copy(alpha = 0.45f))
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun OptionRow(option: GameOption, p: Palette, enabled: Boolean, onClick: () -> Unit) {
    val color = p.kindColor(option.kind)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(p.panelAlt.copy(alpha = if (enabled) 0.75f else 0.35f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill(p.kindLabel(option.kind), color, p, filled = true)
        Spacer(Modifier.width(9.dp))
        Text(
            option.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) p.text else p.muted,
            modifier = Modifier.weight(1f),
        )
        Text("›", color = color, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun StreamingCard(session: GameSession, p: Palette) {
    val accent by animateColorAsState(
        // 先沿用上一幕的场景色；解析到本回合的 p 字段后再平滑切换，避免输出/完成两套颜色
        targetValue = panelAccent(
            session.streamPanel ?: session.save.turns.lastOrNull()?.response?.panel,
            p,
        ),
        animationSpec = tween(260),
        label = "stream-accent",
    )
    val pending = pendingOptionsFor(session)
    Column {
        if (pending.isNotEmpty() || session.lastAction.isNotBlank()) {
            ChosenActions(pending, session.lastAction, p)
            Spacer(Modifier.height(7.dp))
        }
        NeonPanel(p, title = "叙事核心推演中", accent = accent) {
            val preview = session.streamPreview
            if (preview.isNotBlank()) {
                Text(preview, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = accent,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        preview.isNotBlank() -> "接收中，完成后结算数值…"
                        session.app.settings.outputMode == "whole" -> "正在生成完整回复，完成后一次性显示…"
                        else -> "正在生成剧情…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                )
            }
        }
    }
}

private fun pendingOptionsFor(session: GameSession): List<GameOption> {
    if (session.save.turns.isNotEmpty()) {
        return session.save.turns.lastOrNull()?.response?.options.orEmpty()
    }
    return session.pack.opening?.options
        ?.map { GameOption(it.kind, it.text, it.prompt) }
        .orEmpty()
}

@Composable
private fun ErrorCard(message: String, p: Palette, onRetry: () -> Unit, onSettings: () -> Unit) {
    NeonPanel(p, title = "引擎中断", accent = p.danger) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = p.danger)
        Spacer(Modifier.height(8.dp))
        HintText(
            "常见原因：Key 无效、余额不足、模型名错误、网络/CORS 拦截。网页端若被服务商 CORS 拦截，可在 Base URL 填写自建代理。",
            p,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("重试", p, icon = Icons.Outlined.Refresh, onClick = onRetry)
            GhostButton("打开设置", p, icon = Icons.Outlined.Settings, onClick = onSettings)
        }
    }
}

@Composable
private fun EndingCard(ending: String, p: Palette, onLoad: () -> Unit, onLibrary: () -> Unit) {
    NeonPanel(p, title = "结局", accent = p.danger) {
        Text(ending, style = MaterialTheme.typography.titleMedium, color = p.danger)
        Spacer(Modifier.height(8.dp))
        Text(
            "这一局到此为止。你可以读档回到更早的节点，或带着记忆重开。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("读取存档", p, icon = Icons.Outlined.FolderOpen, onClick = onLoad)
            GhostButton("返回主界面", p, icon = Icons.Outlined.Home, onClick = onLibrary)
        }
    }
}

@Composable
private fun GameInputBar(
    session: GameSession,
    pack: WorldPack,
    p: Palette,
    onOpen: (GameModal) -> Unit,
) {
    val app = LocalApp.current
    val focus = remember { FocusRequester() }
    val commands = remember(pack.id, pack.commands) {
        val base = if (pack.commands.isNotEmpty()) pack.commands else defaultCommands()
        val withQuests = if (base.none { it.action == "local:quests" || it.action == "local:quest" }) {
            base + QuickAction("任务", "local:quests")
        } else base
        if (withQuests.none { it.action == "local:characters" || it.action == "local:people" }) {
            withQuests + QuickAction("人物", "local:characters")
        } else withQuests
    }
    fun send() {
        val text = session.draft
        if (text.isNotBlank() && session.canAct()) {
            session.submit(text)
        }
    }
    fun handle(cmd: QuickAction) {
        when (cmd.action) {
            "local:status" -> onOpen(GameModal.Status)
            "local:quests", "local:quest" -> onOpen(GameModal.Quests)
            "local:inventory" -> onOpen(GameModal.Inventory)
            "local:relations" -> onOpen(GameModal.Relations)
            "local:characters", "local:people" -> onOpen(GameModal.Characters)
            "local:map" -> onOpen(GameModal.Map)
            "local:saves" -> onOpen(GameModal.Saves)
            "local:help" -> onOpen(GameModal.Help)
            "local:settings" -> app.navigate(Screen.Settings)
            else -> {
                val prompt = cmd.prefill.ifBlank {
                    if (cmd.action.startsWith("say:")) cmd.action.removePrefix("say:") else cmd.action
                }
                if (prompt.isNotBlank()) {
                    session.draft = prompt
                    runCatching { focus.requestFocus() }
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(p.panel.copy(alpha = 0.96f))
            .padding(top = 6.dp, bottom = 8.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(commands.size) { i ->
                val cmd = commands[i]
                Pill(cmd.label, p.accent, p, onClick = { handle(cmd) })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            DarkField(
                value = session.draft,
                onValueChange = { session.draft = it },
                label = "自由行动",
                palette = p,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        if (app.env.platformName == "Windows" &&
                            event.type == KeyEventType.KeyDown && event.key == Key.Enter && !event.isShiftPressed
                        ) {
                            send()
                            true
                        } else false
                    },
                placeholder = if (session.busy) "引擎正在推演，稍候…" else "输入任何行动，例如：我想潜入公司数据库",
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                enabled = session.canAct(),
            )
            Spacer(Modifier.width(8.dp))
            IconPrimary(
                Icons.AutoMirrored.Filled.Send,
                if (session.busy) "推演中" else "发送",
                p,
                enabled = session.canAct() && session.draft.isNotBlank(),
                onClick = { send() },
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HintText("本地渲染 · 只向你的 AI 发送必要上下文", p, Modifier.weight(1f))
            if (session.save.usage.calls > 0) {
                Text(
                    "本局 ${session.save.usage.calls} 次调用",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
        }
    }
}

private fun defaultCommands(): List<QuickAction> = listOf(
    QuickAction("面板", "local:status"),
    QuickAction("任务", "local:quests"),
    QuickAction("背包", "local:inventory"),
    QuickAction("关系", "local:relations"),
    QuickAction("人物", "local:characters"),
    QuickAction("地图", "local:map"),
    QuickAction("存档", "local:saves"),
    QuickAction("帮助", "local:help"),
)

@Composable
private fun GameModalHost(
    modal: GameModal,
    session: GameSession,
    pack: WorldPack,
    p: Palette,
    onClose: () -> Unit,
    onSwitch: (GameModal) -> Unit,
) {
    val app = LocalApp.current
    when (modal) {
        GameModal.Status -> Modal("角色与状态", p, onClose) {
            StatusCard(pack, session.state, p)
            Spacer(Modifier.height(12.dp))
            RelationsPanel(pack, session.state, p)
            Spacer(Modifier.height(12.dp))
            InventoryPanel(session.state, p)
        }
        GameModal.Characters -> Modal("人物", p, onClose) {
            CharactersContent(pack, session, p)
        }
        GameModal.Quests -> Modal("任务", p, onClose) {
            QuestPanel(session.state, p)
        }
        GameModal.Inventory -> Modal("背包", p, onClose) {
            InventoryPanel(session.state, p)
        }
        GameModal.Relations -> Modal("关系", p, onClose) {
            RelationsPanel(pack, session.state, p)
        }
        GameModal.Map -> Modal("地图", p, onClose) {
            MapPanel(pack, session.state, p)
            Spacer(Modifier.height(10.dp))
            HintText("越级闯入高危区域基本必死。出发前先看危险等级。", p)
        }
        GameModal.Help -> Modal("帮助", p, onClose) {
            HelpContent(p)
        }
        GameModal.Saves -> Modal("存档", p, onClose) {
            SavesContent(session, p, onClose)
        }
        GameModal.Ai -> ProviderPicker(
            p = p,
            providers = app.settings.providers,
            currentProviderId = session.save.providerId,
            defaultProviderId = app.settings.activeProviderId,
            hasTurns = session.save.turns.isNotEmpty(),
            onClose = onClose,
            onPick = { id ->
                onClose()
                app.scope.launch {
                    session.switchProvider(id)
                    app.refreshSaves()
                }
            },
        )
        GameModal.Narrative -> NarrativeLengthModal(
            current = session.save.narrativeLength,
            hasTurns = session.save.turns.isNotEmpty(),
            p = p,
            onClose = onClose,
            onPick = { id ->
                onClose()
                app.scope.launch {
                    session.switchNarrativeLength(id)
                    app.refreshSaves()
                }
            },
        )
        GameModal.Menu -> Modal("菜单", p, onClose, accent = p.accentBright) {
            MenuRow("状态与关系", "查看当前数值、异常与好感", Icons.Outlined.Person, p) { onSwitch(GameModal.Status) }
            MenuRow("人物", "从开场到现在遇到的人物、NPC 与相关资料", Icons.Outlined.Group, p) { onSwitch(GameModal.Characters) }
            MenuRow("任务", "进行中、已完成与失败的任务", Icons.Outlined.Checklist, p) { onSwitch(GameModal.Quests) }
            MenuRow("背包", "查看物品", Icons.Outlined.Inventory2, p) { onSwitch(GameModal.Inventory) }
            MenuRow("存档 / 读档", "本地保存，或读取其他存档", Icons.Outlined.Save, p) { onSwitch(GameModal.Saves) }
            MenuRow(
                "AI 服务商",
                "${session.activeProvider()?.name ?: "未配置"} · 中途更换可能导致缓存失效",
                Icons.Outlined.SmartToy,
                p,
            ) { onSwitch(GameModal.Ai) }
            MenuRow(
                "叙事长度",
                "${NarrativeLengths.of(session.save.narrativeLength).label} · 修改会重建提示词缓存",
                Icons.AutoMirrored.Outlined.Notes,
                p,
            ) { onSwitch(GameModal.Narrative) }
            MenuRow("地图", "查看已探索地点与危险等级", Icons.Outlined.Map, p) { onSwitch(GameModal.Map) }
            MenuRow("设置", "AI、外观、日志与同步", Icons.Outlined.Settings, p) { app.navigate(Screen.Settings) }
            MenuRow("帮助", "玩法与省流原理", Icons.AutoMirrored.Outlined.HelpOutline, p) { onSwitch(GameModal.Help) }
            Spacer(Modifier.height(8.dp))
            GhostButton("返回主界面", p, icon = Icons.Outlined.Home) {
                onClose()
                app.abandonSession()
            }
        }
    }
}

@Composable
private fun SavesContent(session: GameSession, p: Palette, onClose: () -> Unit) {
    val app = LocalApp.current
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("立即保存", p, icon = Icons.Outlined.Save) {
                app.scope.launch {
                    session.saveNow()
                    app.refreshSaves()
                    app.notify("已保存")
                }
            }
            Spacer(Modifier.width(10.dp))
            HintText("存档只写入本机；可在设置里备份到云端。", p)
        }
        Spacer(Modifier.height(12.dp))
        SectionLabel("全部存档", p)
        Spacer(Modifier.height(6.dp))
        val saves = app.saves
        if (saves.isEmpty()) {
            HintText("暂无存档。", p)
        }
        saves.forEach { meta ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.panelAlt.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(meta.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${meta.packName} · ${meta.turnCount} 回合 · ${formatDate(meta.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
                if (meta.id == session.save.id) Pill("当前", p.accentBright, p)
                Spacer(Modifier.width(6.dp))
                GhostButton("读取", p) {
                    onClose()
                    app.openGame(meta.id)
                }
                GhostButton("删除", p) { pendingDelete = meta.id }
            }
            if (pendingDelete == meta.id) {
                Spacer(Modifier.height(4.dp))
                ConfirmRow(
                    palette = p,
                    message = "确定删除「${meta.title}」？此操作不可撤销。",
                    confirmText = "确认删除",
                    onConfirm = {
                        pendingDelete = null
                        app.deleteSave(meta.id)
                    },
                    onCancel = { pendingDelete = null },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun CharactersContent(pack: WorldPack, session: GameSession, p: Palette) {
    val app = LocalApp.current
    val state = session.state
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var faction by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var attitude by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val met = state.npcs.values
        .filter {
            it.met || it.manual || it.lastSeen.isNotBlank() ||
                it.location.isNotBlank() || it.attitude.isNotBlank() || it.note.isNotBlank()
        }
        .sortedWith(
            compareBy<NpcState> { if (it.alive) 0 else 1 }
                .thenBy { if (it.manual) 1 else 0 }
                .thenBy { it.name }
        )

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("添加人物", p) {
                showAdd = !showAdd
            }
            Spacer(Modifier.width(10.dp))
            HintText("从开场到现在已记录 ${met.size} 位人物", p, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        if (showAdd) {
            NeonPanel(p, title = "登记人物", subtitle = "本地记录", accent = p.pink) {
                DarkField(name, { name = it }, "姓名 *", p, placeholder = "例如：酒馆老板 老周")
                Spacer(Modifier.height(6.dp))
                DarkField(role, { role = it }, "身份 / 职业", p, placeholder = "例如：情报贩子")
                Spacer(Modifier.height(6.dp))
                DarkField(faction, { faction = it }, "阵营 / 所属", p)
                Spacer(Modifier.height(6.dp))
                DarkField(location, { location = it }, "所在地点", p)
                Spacer(Modifier.height(6.dp))
                DarkField(attitude, { attitude = it }, "态度", p, placeholder = "例如：警惕 / 友善")
                Spacer(Modifier.height(6.dp))
                DarkField(note, { note = it }, "备注", p, placeholder = "外貌、关系、已知信息……")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("保存人物", p, enabled = name.isNotBlank()) {
                        val n = name
                        val r = role
                        val f = faction
                        val l = location
                        val a = attitude
                        val no = note
                        app.scope.launch {
                            session.addCharacter(n, r, f, l, a, no)
                            app.refreshSaves()
                        }
                        name = ""
                        role = ""
                        faction = ""
                        location = ""
                        attitude = ""
                        note = ""
                        showAdd = false
                        app.notify("已登记人物")
                    }
                    GhostButton("取消", p) { showAdd = false }
                }
            }
            Spacer(Modifier.height(9.dp))
        }

        if (met.isEmpty()) {
            HintText(
                "还没有已相遇的人物。剧情中 NPC 出现或互动后，AI 会通过 k 字段自动记录；也可以点「添加人物」手动登记。",
                p,
            )
        }
        met.forEach { npc ->
            CharacterCard(pack, npc, state.relations[npc.id], p) {
                app.scope.launch {
                    session.removeCharacter(npc.id)
                    app.refreshSaves()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        HintText("人物资料随存档保存；已登记人物会通过紧凑状态行进入后续上下文，帮助 AI 保持人物一致。", p)
    }
}

@Composable
private fun CharacterCard(
    pack: WorldPack,
    npc: NpcState,
    favor: Int?,
    p: Palette,
    onRemove: () -> Unit,
) {
    val def = pack.npc(npc.id) ?: pack.npc(npc.name)
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.panelAlt.copy(alpha = 0.55f))
            .border(1.dp, p.border, shape)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(p.pink.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    npc.name.take(1).ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    color = p.pink,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        npc.name.ifBlank { npc.id },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!npc.alive) {
                        Spacer(Modifier.width(5.dp))
                        Pill("已死亡", p.danger, p)
                    }
                    if (npc.manual) {
                        Spacer(Modifier.width(5.dp))
                        Pill("手动", p.accent, p)
                    }
                }
                val meta = listOfNotNull(
                    npc.role.takeIf { it.isNotBlank() },
                    npc.faction.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
            if (favor != null) {
                Text(
                    "好感 $favor",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.pink,
                )
            }
        }
        val details = buildList {
            if (npc.location.isNotBlank()) add("所在地：${npc.location}")
            if (npc.attitude.isNotBlank()) add("态度：${npc.attitude}")
            if (npc.note.isNotBlank()) add("备注：${npc.note}")
            if (npc.firstSeen.isNotBlank()) add("初遇：${npc.firstSeen}")
            if (npc.lastSeen.isNotBlank() && npc.lastSeen != npc.firstSeen) add("最近：${npc.lastSeen}")
        }
        if (details.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            Text(
                details.joinToString("\n"),
                style = MaterialTheme.typography.bodySmall,
                color = p.text,
            )
        }
        if (def != null) {
            val extra = buildList {
                if (def.personality.isNotBlank()) add("性格：${def.personality.take(60)}")
                if (def.background.isNotBlank()) add("背景：${def.background.take(100)}")
                if (def.storyline.isNotBlank()) add("故事线：${def.storyline.take(140)}")
            }
            if (extra.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    extra.joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
            if (def.deviation != 40 || def.storyline.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "人物故事偏离度：${com.novelgame.ai.core.ai.PromptBuilder.deviationLabel(def.deviation)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.gold,
                )
            }
        }
        if (npc.manual) {
            Spacer(Modifier.height(4.dp))
            GhostButton("移除手动人物", p, onClick = onRemove)
        }
    }
}

@Composable
private fun NarrativeLengthModal(
    current: String,
    hasTurns: Boolean,
    p: Palette,
    onClose: () -> Unit,
    onPick: (String) -> Unit,
) {
    var pending by remember { mutableStateOf<String?>(null) }

    fun request(id: String) {
        if (hasTurns && id != current) pending = id else onPick(id)
    }

    Modal("叙事长度", p, onClose, accent = p.purple) {
        Text(
            "叙事长度会写入本存档的系统提示词，决定 AI 每回合写 1~2 句还是 6~10 句。" +
                "长度越长，输出 Token 越多，剧情信息密度也会变化。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(10.dp))

        val target = pending
        if (target != null) {
            NeonPanel(p, accent = p.gold, title = "修改叙事长度") {
                Text(
                    "已有剧情时修改会改变系统提示词，之前建立的前缀缓存从下一回合起失效，" +
                        "之后可能出现更多未缓存输入 Token。历史、状态与选项不受影响。",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.text,
                )
                Spacer(Modifier.height(9.dp))
                ConfirmRow(
                    palette = p,
                    message = "仍要改为「${NarrativeLengths.of(target).label}」吗？",
                    confirmText = "确认修改",
                    danger = false,
                    onConfirm = {
                        pending = null
                        onPick(target)
                    },
                    onCancel = { pending = null },
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        NarrativeLengths.all.forEach { spec ->
            val selected = spec.id == current
            val shape = RoundedCornerShape(9.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) p.purple.copy(alpha = 0.14f) else p.panelAlt.copy(alpha = 0.5f))
                    .border(1.dp, if (selected) p.purple else p.border, shape)
                    .clickable { request(spec.id) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            spec.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(6.dp))
                        Pill("${spec.sentences} 句 · ≤${spec.maxChars} 字", p.purple, p)
                    }
                    Text(spec.hint, style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = p.green, modifier = Modifier.size(19.dp))
                }
            }
            Spacer(Modifier.height(7.dp))
        }

        HintText(
            "建议在新开存档时决定；如果中途修改，确认提示后再继续。",
            p,
        )
    }
}

@Composable
private fun MenuRow(title: String, subtitle: String, icon: ImageVector, p: Palette, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(p.accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = p.accent)
    }
}
