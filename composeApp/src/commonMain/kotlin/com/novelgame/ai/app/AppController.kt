package com.novelgame.ai.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.novelgame.ai.core.BuildInfo
import com.novelgame.ai.core.ai.AiRouter
import com.novelgame.ai.core.crypto.PackSeal
import com.novelgame.ai.core.engine.GameEngine
import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.model.CharacterSetup
import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.SaveMeta
import com.novelgame.ai.core.model.Terms
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.model.defaultProviders
import com.novelgame.ai.core.model.validate
import com.novelgame.ai.core.storage.GameRepository
import com.novelgame.ai.core.storage.ImportResult
import com.novelgame.ai.core.sync.SyncOutcome
import com.novelgame.ai.core.sync.SyncService
import com.novelgame.ai.core.update.UpdateInfo
import com.novelgame.ai.core.update.UpdateResult
import com.novelgame.ai.core.update.UpdateService
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.PrettyJson
import com.novelgame.ai.core.util.newId
import com.novelgame.ai.core.util.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppController(val env: AppEnv) {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val repo = GameRepository(env.store)
    val sync = SyncService(env.http, repo)
    val router = AiRouter(env.http)
    val updater = UpdateService(env.http)

    var ready by mutableStateOf(false)
        private set
    var settings by mutableStateOf(AppSettings())
        private set
    var packs by mutableStateOf<List<WorldPack>>(emptyList())
        private set
    var saves by mutableStateOf<List<SaveMeta>>(emptyList())
        private set
    var screen by mutableStateOf<Screen>(Screen.Library)
        private set
    var session by mutableStateOf<GameSession?>(null)
        private set
    var toast by mutableStateOf<String?>(null)
        private set
    var globalBusy by mutableStateOf(false)
        private set
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    var updateMessage by mutableStateOf<String?>(null)
        private set
    var updateDownloading by mutableStateOf(false)
        private set
    var updateProgress by mutableStateOf(0f)
        private set
    var updateInstallMessage by mutableStateOf<String?>(null)
        private set
    var termsDeclined by mutableStateOf(false)
        private set

    val needsTerms: Boolean
        get() = settings.acceptedTermsVersion < Terms.VERSION

    private var backupJob: Job? = null

    val activePack: WorldPack?
        get() = session?.pack ?: (screen as? Screen.NewGame)?.pack

    suspend fun load() {
        AppLog.init(env.store, scope)
        AppLog.info("system", "启动 v${BuildInfo.DISPLAY} · ${env.platformName}")
        AppLog.info("system", env.systemInfo.ifBlank { "平台信息不可用" })
        AppLog.info("system", "数据目录：${env.dataDir}")
        try {
            settings = mergeDefaults(repo.loadSettings())
            packs = repo.allPacks()
            saves = repo.listSaves()
            AppLog.info("storage", "载入完成：${packs.size} 个世界包，${saves.size} 个存档")
        } catch (e: Exception) {
            AppLog.error("storage", "载入本地数据失败", e)
            notify("载入本地数据失败：${e.message ?: "未知错误"}")
            packs = repo.bundledPacks()
        } finally {
            ready = true
            maybeAutoCheckUpdates()
        }
    }

    private fun maybeAutoCheckUpdates() {
        val cfg = settings.update
        if (!cfg.autoCheck) return
        if (nowMillis() - cfg.lastCheckAt < 12 * 60 * 60 * 1000L) return
        scope.launch { checkUpdates(manual = false) }
    }

    suspend fun checkUpdates(manual: Boolean): UpdateResult {
        if (updateChecking) return UpdateResult(false, "正在检查更新…")
        updateChecking = true
        updateMessage = null
        val result = runCatching { updater.check(settings.update, env.platformName) }.getOrElse {
            AppLog.error("update", "检查更新异常", it)
            UpdateResult(false, "检查更新失败：${it.message ?: "未知错误"}")
        }
        updateChecking = false
        updateMessage = if (manual || result.ok) result.message else null
        // 无论成功失败都记录检查时间，避免离线时每次启动都请求
        val next = settings.copy(update = settings.update.copy(lastCheckAt = nowMillis()))
        saveSettings(next)
        if (result.ok) {
            updateInfo = if (result.newer) result.info else null
            AppLog.info("update", "${result.message}${result.info?.tag?.let { " · $it" } ?: ""}")
            if (!manual && result.newer) {
                val info = result.info
                if (info != null && info.tag != settings.update.skippedTag) {
                    notify("发现新版本 ${info.tag}，可在「设置 · 更新」查看")
                }
            }
        } else {
            AppLog.warn("update", result.message)
            if (manual) notify(result.message)
        }
        return result
    }

    fun clearUpdateState() {
        updateMessage = null
        updateInfo = null
        updateInstallMessage = null
        updateProgress = 0f
    }

    fun skipUpdate(tag: String) {
        if (tag.isBlank()) return
        saveSettings(settings.copy(update = settings.update.copy(skippedTag = tag)))
        updateInfo = null
        notify("已跳过版本 $tag")
    }

    /** 兼容旧入口：没有平台安装器时打开下载链接。 */
    fun downloadUpdate() {
        val info = updateInfo ?: return
        val url = info.downloadUrl ?: info.assetUrl ?: info.pageUrl
        AppLog.info("update", "打开更新链接：${info.tag} · $url")
        openExternalUrl(url)
    }

    suspend fun installUpdateNow() {
        val info = updateInfo ?: return
        val url = info.downloadUrl ?: info.assetUrl ?: info.pageUrl
        val installer = env.installUpdate
        if (installer == null) {
            downloadUpdate()
            updateInstallMessage = "当前平台不支持应用内安装，已打开下载链接。"
            return
        }
        if (updateDownloading) return
        updateDownloading = true
        updateProgress = 0f
        updateInstallMessage = null
        try {
            val result = installer(url, info.assetName ?: "Xujie-update", { progress ->
                updateProgress = progress.coerceIn(0f, 1f)
            })
            updateInstallMessage = result
            AppLog.info("update", "应用内更新：${info.tag} · $result")
        } catch (e: Exception) {
            updateInstallMessage = "更新失败：${e.message ?: "未知错误"}"
            AppLog.error("update", "应用内更新失败：${info.tag}", e)
        } finally {
            updateDownloading = false
        }
    }

    fun openReleasePage() {
        val info = updateInfo ?: return
        openExternalUrl(info.pageUrl)
    }

    private fun mergeDefaults(loaded: AppSettings): AppSettings {
        val defaults = defaultProviders()
        val byId = loaded.providers.associateBy { it.id }
        val merged = defaults.map { def -> byId[def.id] ?: def } +
            loaded.providers.filter { p -> defaults.none { it.id == p.id } }
        return loaded.copy(providers = merged)
    }

    fun navigate(target: Screen) {
        if (target == Screen.Game && session == null) return
        AppLog.info("ui", "导航：${screen.label()} → ${target.label()}")
        screen = target
    }

    fun back() {
        val from = screen
        screen = when (screen) {
            is Screen.PackEditor -> Screen.Packs
            is Screen.NewGame -> Screen.Library
            Screen.Settings -> if (session != null) Screen.Game else Screen.Library
            Screen.Packs -> if (session != null) Screen.Game else Screen.Library
            Screen.Saves -> if (session != null) Screen.Game else Screen.Library
            Screen.Game -> {
                session?.let { s -> scope.launch { s.saveNow() } }
                session = null
                Screen.Library
            }
            Screen.Library -> Screen.Library
        }
        AppLog.info("ui", "返回：${from.label()} → ${screen.label()}")
    }

    fun openExternalUrl(url: String) {
        val safe = url.trim()
        if (!safe.startsWith("https://") && !safe.startsWith("http://")) return
        AppLog.info("ui", "打开外部链接：$safe")
        runCatching { env.openUrl(safe) }.onFailure {
            AppLog.warn("ui", "无法打开链接：${safe} · ${it.message ?: "未知错误"}")
        }
    }

    fun notify(message: String) {
        if (message.isNotBlank()) AppLog.info("ui", "提示：$message")
        toast = message
        scope.launch {
            delay(4200)
            if (toast == message) toast = null
        }
    }

    suspend fun refreshSaves() {
        saves = repo.listSaves()
    }

    fun saveSettings(next: AppSettings, persist: Boolean = true) {
        val prev = settings
        settings = next
        val changed = buildList {
            if (next.themeMode != prev.themeMode) add("明暗=${next.themeMode}")
            if (next.themeStyle != prev.themeStyle) add("风格=${next.themeStyle}")
            if (next.fontFamilyId != prev.fontFamilyId) add("字体=${next.fontFamilyId}")
            if (next.historyLayout != prev.historyLayout) add("阅读=${next.historyLayout}")
            if (next.contextTurns != prev.contextTurns) add("上下文=${next.contextTurns}")
            if (next.autoSummarize != prev.autoSummarize) add("自动摘要=${next.autoSummarize}")
            if (next.activeProviderId != prev.activeProviderId) add("服务商=${next.activeProviderId}")
        }
        if (changed.isNotEmpty()) AppLog.info("settings", "设置更新：${changed.joinToString(" · ")}")
        if (persist) {
            scope.launch {
                runCatching { repo.saveSettings(next) }
                    .onFailure { AppLog.error("storage", "保存设置失败", it) }
            }
        }
    }

    fun dismissOnboarding() {
        saveSettings(settings.copy(acceptedLocalOnly = true))
    }

    fun acceptTerms() {
        AppLog.info("terms", "用户同意使用条款 v${Terms.VERSION}")
        saveSettings(settings.copy(acceptedTermsVersion = Terms.VERSION))
        termsDeclined = false
    }

    fun declineTerms() {
        AppLog.warn("terms", "用户拒绝使用条款 v${Terms.VERSION}")
        termsDeclined = true
        runCatching { env.exitApp() }.onFailure {
            AppLog.error("terms", "退出应用失败", it)
        }
    }

    /** 存档指定的服务商；未指定时回落到设置中的默认服务商。 */
    fun providerForSave(save: SaveGame): ProviderConfig? {
        val id = save.providerId.ifBlank { settings.activeProviderId }
        return settings.providers.firstOrNull { it.id == id } ?: settings.active()
    }

    fun providerLabel(id: String): String {
        if (id.isBlank()) {
            return "默认 · ${settings.active()?.name ?: "未配置"}"
        }
        val name = settings.providers.firstOrNull { it.id == id }?.name ?: id
        return if (id == settings.activeProviderId) "$name · 默认" else name
    }

    fun changeSaveProvider(saveId: String, providerId: String) {
        scope.launch {
            val current = session
            if (current?.save?.id == saveId) {
                current.switchProvider(providerId)
            } else {
                val save = repo.loadSave(saveId) ?: return@launch
                repo.saveGame(save.copy(providerId = providerId, updatedAt = nowMillis()))
            }
            refreshSaves()
            notify("已更换存档的 AI 服务商：${providerLabel(providerId)}")
        }
    }

    fun openGame(saveId: String) {
        scope.launch {
            globalBusy = true
            try {
                val save = repo.loadSave(saveId) ?: run {
                    AppLog.warn("storage", "读取存档失败：$saveId 不存在")
                    notify("存档不存在")
                    return@launch
                }
                val pack = packs.firstOrNull { it.id == save.packId } ?: run {
                    AppLog.warn("storage", "存档 ${save.id} 缺少世界包：${save.packId}")
                    notify("找不到存档对应的世界包：${save.packId}")
                    return@launch
                }
                AppLog.info("game", "读取存档：${save.title}（${save.id}，${save.turns.size} 回合）")
                session = GameSession(this@AppController, pack, save)
                screen = Screen.Game
            } finally {
                globalBusy = false
            }
        }
    }

    fun newGame(
        pack: WorldPack,
        setup: CharacterSetup,
        providerId: String = "",
        narrativeLength: String = com.novelgame.ai.core.model.NarrativeLengths.STANDARD,
    ) {
        scope.launch {
            globalBusy = true
            try {
                val state = GameEngine.createState(pack, setup)
                val now = nowMillis()
                val title = "${state.codeName.ifBlank { state.name }} · ${pack.name}"
                val save = SaveGame(
                    id = newId("s_"),
                    packId = pack.id,
                    packName = pack.name,
                    title = title,
                    providerId = providerId,
                    narrativeLength = narrativeLength,
                    createdAt = now,
                    updatedAt = now,
                    state = state,
                )
                repo.saveGame(save)
                refreshSaves()
                AppLog.info("game", "创建存档：${pack.name} · ${save.title}（${save.id}）")
                session = GameSession(this@AppController, pack, save)
                screen = Screen.Game
            } catch (e: Exception) {
                AppLog.error("game", "创建存档失败：${pack.id}", e)
                notify("创建存档失败：${e.message ?: "未知错误"}")
            } finally {
                globalBusy = false
            }
        }
    }

    fun abandonSession() {
        val s = session ?: return
        scope.launch {
            s.saveNow()
            AppLog.info("game", "退出当前会话：${s.save.id}")
            session = null
            screen = Screen.Library
            refreshSaves()
        }
    }

    fun deleteSave(id: String) {
        scope.launch {
            repo.deleteSave(id)
            AppLog.info("storage", "删除存档：$id")
            if (session?.save?.id == id) {
                session = null
                screen = Screen.Library
            }
            refreshSaves()
            notify("存档已删除")
        }
    }

    fun deletePack(pack: WorldPack) {
        scope.launch {
            if (!repo.isCustomPack(pack.id)) {
                notify("内置世界包不可删除")
                return@launch
            }
            repo.deletePack(pack.id)
            AppLog.info("storage", "删除世界包：${pack.id}")
            packs = repo.allPacks()
            notify("已删除世界包「${pack.name}」")
        }
    }

    fun importPack(jsonText: String, onResult: (String?) -> Unit = {}) {
        scope.launch {
            val error = runCatching {
                val raw = jsonText.trim()
                if (PackSeal.isSealed(raw)) {
                    val pack = repo.saveSealedPack(raw)
                    packs = repo.allPacks()
                    AppLog.info("pack", "导入加密世界包：${pack.id} · ${pack.name}")
                    notify("已导入加密世界包「${pack.name}」，仅可游玩，不能查看或编辑")
                    return@runCatching null
                }
                var pack = AppJson.decodeFromString<WorldPack>(raw)
                if (pack.id.isBlank()) pack = pack.copy(id = newId("pack_"))
                val validation = pack.validate()
                if (!validation.ok) {
                    validation.errors.joinToString("；")
                } else {
                    repo.savePack(pack)
                    packs = repo.allPacks()
                    AppLog.info("pack", "导入世界包：${pack.id} · ${pack.name}")
                    notify("已导入世界包「${pack.name}」")
                    null
                }
            }.getOrElse {
                AppLog.error("pack", "导入世界包失败", it)
                "解析失败：${it.message?.take(160) ?: "格式错误"}"
            }
            onResult(error)
        }
    }

    fun savePack(pack: WorldPack, onDone: (String?) -> Unit = {}) {
        scope.launch {
            val error = runCatching {
                val validation = pack.validate()
                if (!validation.ok) return@runCatching validation.errors.joinToString("；")
                repo.savePack(pack)
                packs = repo.allPacks()
                AppLog.info("pack", "保存世界包：${pack.id} · ${pack.name}")
                notify("世界包「${pack.name}」已保存")
                null
            }.getOrElse {
                AppLog.error("pack", "保存世界包失败：${pack.id}", it)
                it.message ?: "保存失败"
            }
            onDone(error)
        }
    }

    fun packJson(pack: WorldPack): String =
        if (pack.sealed) "" else PrettyJson.encodeToString(WorldPack.serializer(), pack.copy(sealed = false))

    /** 导出加密包：接收者可导入游玩，但本地只保存密文且不能编辑。 */
    fun sealedPackJson(pack: WorldPack): String {
        if (pack.sealed) return ""
        val text = PackSeal.seal(pack, nowMillis())
        AppLog.info("pack", "导出加密世界包：${pack.id} · ${pack.name}（${text.length} 字符）")
        return text
    }

    suspend fun exportBundleSuspend(): String {
        val text = repo.exportBundle()
        AppLog.info("data", "导出全部数据：${text.length} 字符")
        return text
    }

    suspend fun importBundle(text: String, includeSettings: Boolean): ImportResult {
        val result = repo.importBundle(text, includeSettings)
        settings = mergeDefaults(repo.loadSettings())
        packs = repo.allPacks()
        saves = repo.listSaves()
        AppLog.info(
            "data",
            "导入数据：${result.packs} 个世界包，${result.saves} 个存档，设置=${result.settings}，错误=${result.errors.size}",
        )
        return result
    }

    suspend fun testProvider(cfg: ProviderConfig): Pair<Boolean, String> {
        val start = nowMillis()
        AppLog.info("ai", "测试连接：${cfg.name}/${cfg.model} @ ${cfg.baseUrl}")
        return try {
            val res = router.test(cfg)
            val ms = nowMillis() - start
            val usage = if (res.promptTokens != null || res.completionTokens != null) {
                " · tokens ${res.promptTokens ?: "?"}/${res.completionTokens ?: "?"}"
            } else ""
            AppLog.info("ai", "连接成功：${cfg.name} · ${ms}ms$usage")
            true to "连接成功 · ${ms}ms$usage"
        } catch (e: Exception) {
            AppLog.error("ai", "连接失败：${cfg.name}/${cfg.model}", e)
            false to (e.message ?: "连接失败")
        }
    }

    suspend fun testCloud(): SyncOutcome {
        val outcome = sync.test(settings.cloud)
        if (outcome.ok) AppLog.info("sync", "云同步连接正常：${settings.cloud.mode}")
        else AppLog.warn("sync", "云同步连接失败：${outcome.message}")
        return outcome
    }

    suspend fun backupNow(): SyncOutcome {
        val outcome = sync.backup(settings.cloud)
        if (outcome.ok) {
            AppLog.info("sync", "备份完成：${outcome.message}")
            updateCloudStatus(outcome.message)
        } else {
            AppLog.error("sync", "备份失败：${outcome.message}")
        }
        return outcome
    }

    suspend fun restoreNow(): SyncOutcome {
        val outcome = sync.restore(settings.cloud)
        if (outcome.ok) {
            AppLog.info("sync", "恢复完成：${outcome.message}")
            updateCloudStatus(outcome.message)
            saves = repo.listSaves()
            packs = repo.allPacks()
            settings = mergeDefaults(repo.loadSettings())
        } else {
            AppLog.error("sync", "恢复失败：${outcome.message}")
        }
        return outcome
    }

    fun launchAutoBackup() {
        if (backupJob?.isActive == true) return
        val cloud = settings.cloud
        if (cloud.mode == "none") return
        backupJob = scope.launch {
            val outcome = sync.backup(cloud)
            if (outcome.ok) {
                AppLog.info("sync", "自动备份完成：${outcome.message}")
                updateCloudStatus(outcome.message)
            } else {
                AppLog.warn("sync", "自动备份失败：${outcome.message}")
            }
        }
    }

    private fun updateCloudStatus(message: String) {
        val next = settings.copy(
            cloud = settings.cloud.copy(
                lastSyncAt = nowMillis(),
                lastSyncMessage = message,
            )
        )
        settings = next
        scope.launch { runCatching { repo.saveSettings(next) } }
    }

    fun wipeAll() {
        scope.launch {
            globalBusy = true
            try {
                saves.forEach { repo.deleteSave(it.id) }
                for (pack in packs) {
                    if (repo.isCustomPack(pack.id)) repo.deletePack(pack.id)
                }
                session = null
                screen = Screen.Library
                saves = repo.listSaves()
                packs = repo.allPacks()
                AppLog.warn("data", "清空本地存档与自定义世界包（API 配置保留）")
                notify("本地存档与自定义世界包已清空（API 配置保留）")
            } finally {
                globalBusy = false
            }
        }
    }

    fun platformLabel(): String = when (env.platformName) {
        "Web" -> "网页端"
        "Android" -> "安卓端"
        "Windows" -> "Windows 桌面端"
        else -> env.platformName
    }
}
