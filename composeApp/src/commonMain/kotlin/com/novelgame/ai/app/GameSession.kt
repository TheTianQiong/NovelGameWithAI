package com.novelgame.ai.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.novelgame.ai.core.ai.AiException
import com.novelgame.ai.core.ai.PromptBuilder
import com.novelgame.ai.core.ai.ResponseParser
import com.novelgame.ai.core.engine.GameEngine
import com.novelgame.ai.core.model.GameTurn
import com.novelgame.ai.core.model.NpcState
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.estimateMessagesTokens
import com.novelgame.ai.core.util.estimateTokens
import com.novelgame.ai.core.util.extractPartialNarrative
import com.novelgame.ai.core.util.newId
import com.novelgame.ai.core.util.nowMillis
import kotlinx.coroutines.launch

/**
 * 单局游戏会话。所有数值以本地 GameState 为准，AI 只返回增量。
 */
class GameSession(
    val app: AppController,
    val pack: WorldPack,
    initial: SaveGame,
) {
    var save by mutableStateOf(initial)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var streamPreview by mutableStateOf("")
        private set
    /** 流式输出中从半成品 JSON 提前读到的场景类型，用于和完成态保持同一配色。 */
    var streamPanel by mutableStateOf<String?>(null)
        private set
    var draft by mutableStateOf("")
    var lastLogs by mutableStateOf<List<String>>(emptyList())
        private set
    var lastRaw by mutableStateOf("")
        private set

    private var started = false
    private var warmed = false
    var lastAction by mutableStateOf("")
        private set

    val state get() = save.state
    val ending get() = save.ending
    val opening get() = pack.opening
    val showOpening: Boolean
        get() = save.turns.isEmpty() && pack.opening?.narr?.isNotBlank() == true

    fun activeProvider() = app.providerForSave(save)

    fun effectiveProviderId(): String =
        save.providerId.ifBlank { app.settings.activeProviderId }

    /**
     * 中途更换服务商。新服务商没有已建立的前缀缓存，客户端只提示用户，
     * 历史与本地状态保持不变。
     */
    suspend fun switchProvider(id: String) {
        if (id == save.providerId) return
        val before = activeProvider()?.name ?: "未配置"
        save = save.copy(providerId = id, updatedAt = nowMillis())
        warmed = false
        app.repo.saveGame(save)
        AppLog.info("ai", "存档 ${save.id} 更换服务商：$before → ${activeProvider()?.name ?: "未配置"}")
    }

    /**
     * 修改叙事长度会改变系统提示词，前缀缓存从下一回合起需要重新建立。
     */
    suspend fun switchNarrativeLength(id: String) {
        if (id == save.narrativeLength) return
        val before = com.novelgame.ai.core.model.NarrativeLengths.of(save.narrativeLength).label
        save = save.copy(narrativeLength = id, updatedAt = nowMillis())
        app.repo.saveGame(save)
        val after = com.novelgame.ai.core.model.NarrativeLengths.of(id).label
        AppLog.info("ai", "存档 ${save.id} 叙事长度：$before → $after（提示词前缀缓存需重建）")
    }

    /** 在「人物」页手动登记主角遇到的人物；同名人物会补全资料而不是重复创建。 */
    suspend fun addCharacter(
        name: String,
        role: String,
        faction: String,
        location: String,
        attitude: String,
        note: String,
    ) {
        val cleanName = name.trim().take(24)
        if (cleanName.isBlank()) return
        val existing = save.state.npcs.values.firstOrNull { it.name == cleanName }
        val id = existing?.id ?: newId("npc_")
        val npc = NpcState(
            id = id,
            name = cleanName,
            role = role.trim().take(24).ifBlank { existing?.role.orEmpty() },
            faction = faction.trim().take(24).ifBlank { existing?.faction.orEmpty() },
            location = location.trim().take(30).ifBlank { existing?.location.orEmpty() },
            attitude = attitude.trim().take(24).ifBlank { existing?.attitude.orEmpty() },
            note = note.trim().take(80).ifBlank { existing?.note.orEmpty() },
            alive = existing?.alive ?: true,
            lastSeen = save.state.timeLabel,
            met = true,
            firstSeen = existing?.firstSeen?.ifBlank { save.state.timeLabel } ?: save.state.timeLabel,
            manual = existing?.manual ?: true,
        )
        save = save.copy(
            state = save.state.copy(npcs = save.state.npcs + (id to npc)),
            updatedAt = nowMillis(),
        )
        app.repo.saveGame(save)
        AppLog.info("game", "登记人物：$cleanName（${save.id}）")
    }

    suspend fun removeCharacter(id: String) {
        val npc = save.state.npcs[id] ?: return
        if (!npc.manual) return
        save = save.copy(
            state = save.state.copy(npcs = save.state.npcs - id),
            updatedAt = nowMillis(),
        )
        app.repo.saveGame(save)
        AppLog.info("game", "移除手动人物：${npc.name}（${save.id}）")
    }

    fun canAct(): Boolean = !busy && ending == null

    fun submit(raw: String) {
        val action = raw.trim()
        if (action.isEmpty() || !canAct()) return
        draft = ""
        lastAction = action
        error = null
        streamPreview = ""
        streamPanel = null
        busy = true

        app.scope.launch {
            val provider = activeProvider()
            if (provider == null || !provider.configured) {
                AppLog.warn("game", "提交失败：没有可用的 AI 配置")
                error = "还没有可用的 AI 配置。请到「设置 · AI 服务」填写 API 地址、密钥与模型。"
                draft = action
                busy = false
                return@launch
            }
            if (provider.apiKey.isBlank() &&
                !provider.baseUrl.contains("localhost") &&
                !provider.baseUrl.contains("127.0.0.1")
            ) {
                AppLog.warn("ai", "「${provider.name}」未填写 API Key，已阻止请求")
                error = "「${provider.name}」尚未填写 API Key。请到设置中补全。"
                draft = action
                busy = false
                return@launch
            }

            val messages = PromptBuilder.buildMessages(pack, save, action, app.settings.contextTurns)
            val rawBuilder = StringBuilder()
            val outputStream = app.settings.outputMode == "stream"
            val cfg = provider.copy(stream = outputStream)
            val startedAt = nowMillis()
            AppLog.info(
                "game",
                "提交行动：存档=${save.id} 回合=${save.turns.size + 1} 模型=${provider.name}/${provider.model} " +
                    "上下文=${app.settings.contextTurns} 行动=${action.take(120)}",
            )
            try {
                val result = app.router.chat(cfg, messages) { chunk ->
                    rawBuilder.append(chunk)
                    if (outputStream) {
                        val partial = extractPartialNarrative(rawBuilder.toString())
                        if (partial.isNotEmpty()) streamPreview = partial
                        val panel = partialPanel(rawBuilder)
                        if (panel != null) streamPanel = panel
                    }
                }

                val resp = ResponseParser.parse(result.text, pack)
                val base = save
                val applied = GameEngine.apply(pack, base.state, resp)
                val now = nowMillis()
                val promptTokens = result.promptTokens
                    ?: estimateMessagesTokens(messages.map { it.content })
                val completionTokens = result.completionTokens ?: estimateTokens(result.text)
                val cachedTokens = result.cachedTokens
                val cacheInputTokens = result.cacheInputTokens
                val turn = GameTurn(
                    id = base.turns.size + 1,
                    player = action,
                    response = resp,
                    raw = result.text,
                    ts = now,
                    promptTokens = promptTokens,
                    completionTokens = completionTokens,
                    cachedTokens = cachedTokens,
                    cacheInputTokens = cacheInputTokens,
                    logs = applied.logs,
                )
                val memories = if (!resp.memory.isNullOrBlank()) {
                    (base.memories + resp.memory!!.trim().take(60)).takeLast(30)
                } else base.memories

                val updated = base.copy(
                    state = applied.state,
                    turns = base.turns + turn,
                    memories = memories,
                    summary = base.summary,
                    updatedAt = now,
                    ending = applied.ending ?: base.ending,
                    usage = base.usage.copy(
                        promptTokens = base.usage.promptTokens + promptTokens,
                        completionTokens = base.usage.completionTokens + completionTokens,
                        calls = base.usage.calls + 1,
                        savedEstimate = base.usage.savedEstimate + 650,
                        cachedTokens = base.usage.cachedTokens + (cachedTokens ?: 0),
                        cacheInputTokens = base.usage.cacheInputTokens + (cacheInputTokens ?: 0),
                    ),
                )
                save = updated
                lastLogs = applied.logs
                lastRaw = result.text
                app.repo.saveGame(updated)
                app.refreshSaves()
                busy = false
                streamPreview = ""
                streamPanel = null
                AppLog.info(
                    "game",
                    "回合完成：${nowMillis() - startedAt}ms · 输入=$promptTokens 输出=$completionTokens " +
                        "缓存=${cachedTokens ?: 0}/${cacheInputTokens ?: 0} · 日志=${applied.logs.size} 条" +
                        (if (applied.ending != null) " · 结局" else ""),
                )
                maybeSummarize()
                maybeAutoBackup()
            } catch (e: Exception) {
                AppLog.error("ai", "请求失败：${provider.name}/${provider.model}", e)
                error = when (e) {
                    is AiException -> e.message ?: "请求失败"
                    else -> e.message ?: "请求失败"
                }
                draft = action
                busy = false
                streamPreview = ""
                streamPanel = null
            }
        }
    }

    fun startIfNeeded() {
        if (started) return
        started = true
        if (save.turns.isEmpty() && pack.opening?.narr.isNullOrBlank() && ending == null) {
            submit("开始游戏。请直接给出开场剧情与初始选项。")
        }
    }

    /**
     * 同一段固定系统提示词先发一次极短请求，让服务商前缀缓存提前建立。
     * 只在新开局、有本地开场、开启设置且尚未预热时执行；不计入存档用量。
     */
    fun prewarmIfNeeded() {
        if (warmed || !app.settings.prewarmCache) return
        if (save.turns.isNotEmpty() || pack.opening?.narr.isNullOrBlank()) return
        val provider = activeProvider() ?: return
        if (!provider.configured) return
        warmed = true
        val cfg = provider.copy(
            maxTokens = 8,
            temperature = 0.0,
            jsonMode = false,
            stream = false,
        )
        app.scope.launch {
            try {
                val messages = PromptBuilder.buildMessages(pack, save, "预热上下文，只回复 OK。", 2)
                val started = nowMillis()
                val res = app.router.chat(cfg, messages)
                AppLog.info(
                    "cache",
                    "上下文预热完成：${nowMillis() - started}ms · ${provider.name} · " +
                        "输入 ${res.promptTokens ?: "?"} 缓存 ${res.cachedTokens ?: "?"}",
                )
            } catch (e: Exception) {
                AppLog.warn("cache", "上下文预热失败：${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun retry() {
        if (lastAction.isNotBlank() && canAct()) submit(lastAction)
    }

    fun optionAction(text: String): String = text

    suspend fun saveNow() {
        app.repo.saveGame(save)
        AppLog.info("storage", "手动保存：${save.title}（${save.id}，${save.turns.size} 回合）")
    }

    private fun maybeSummarize() {
        val settings = app.settings
        if (!settings.autoSummarize) return
        val every = settings.summarizeEvery.coerceIn(4, 40)
        if (save.turns.size - save.summarizedTurns < every) return
        val keep = settings.contextTurns.coerceIn(2, 30)
        val endExclusive = save.turns.size - keep
        if (endExclusive <= save.summarizedTurns) return
        val provider = activeProvider() ?: return
        val chunk = save.turns.subList(save.summarizedTurns, endExclusive)
        val snapshotSummary = save.summary
        val cfg = provider.copy(
            model = provider.smallModel.ifBlank { provider.model },
            maxTokens = 500,
            jsonMode = false,
            stream = false,
            temperature = 0.3,
        )
        app.scope.launch {
            try {
                val res = app.router.chat(cfg, PromptBuilder.summaryPrompt(pack, snapshotSummary, chunk))
                if (res.text.isNotBlank()) {
                    val current = save
                    save = current.copy(
                        summary = res.text.trim().take(400),
                        summarizedTurns = maxOf(current.summarizedTurns, endExclusive),
                        usage = current.usage.copy(
                            promptTokens = current.usage.promptTokens +
                                (res.promptTokens ?: estimateMessagesTokens(chunk.map { it.player })),
                            completionTokens = current.usage.completionTokens +
                                (res.completionTokens ?: estimateTokens(res.text)),
                            calls = current.usage.calls + 1,
                            cachedTokens = current.usage.cachedTokens + (res.cachedTokens ?: 0),
                            cacheInputTokens = current.usage.cacheInputTokens + (res.cacheInputTokens ?: 0),
                        ),
                    )
                    app.repo.saveGame(save)
                    AppLog.info("ai", "剧情摘要完成：覆盖至第 $endExclusive 回合")
                }
            } catch (e: Exception) {
                // 摘要失败不影响主流程；下回合会再尝试
                AppLog.warn("ai", "剧情摘要失败：${e.message ?: e::class.simpleName}")
            }
        }
    }

    private fun maybeAutoBackup() {
        val cloud = app.settings.cloud
        if (!cloud.autoBackup || cloud.mode == "none") return
        if (save.turns.size % 3 != 0) return
        app.launchAutoBackup()
    }
}

private val PARTIAL_PANEL = Regex("\"p\"\\s*:\\s*\"([a-zA-Z]+)\"")

private fun partialPanel(raw: CharSequence): String? =
    PARTIAL_PANEL.find(raw)?.groupValues?.getOrNull(1)

