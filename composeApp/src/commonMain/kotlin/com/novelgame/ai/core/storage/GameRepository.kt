package com.novelgame.ai.core.storage

import com.novelgame.ai.core.crypto.PackSeal
import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.model.ExportBundle
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.SaveMeta
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.model.validate
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.PrettyJson
import com.novelgame.ai.data.BundledPacks

data class ImportResult(
    val packs: Int,
    val saves: Int,
    val settings: Boolean,
    val errors: List<String>,
)

/** 世界包在本地存储中的原始条目；sealed=true 时 raw 是密文封装。 */
data class PackFile(
    val id: String,
    val name: String,
    val raw: String,
    val sealed: Boolean,
)

class GameRepository(private val store: LocalStore) {

    suspend fun loadSettings(): AppSettings {
        val raw = store.read("settings.json") ?: return AppSettings()
        return runCatching { AppJson.decodeFromString<AppSettings>(raw) }.getOrElse { AppSettings() }
    }

    suspend fun saveSettings(settings: AppSettings) {
        store.write("settings.json", AppJson.encodeToString(AppSettings.serializer(), settings))
    }

    suspend fun bundledPacks(): List<WorldPack> = BundledPacks.all()

    /**
     * 读取本地原始包条目。加密包保持密文原样，便于云同步与整包导出时
     * 不会把作者保护的内容还原成明文。
     */
    suspend fun customPackFiles(): List<PackFile> {
        val files = store.list("packs/").filter { it.endsWith(".json") }
        return files.mapNotNull { path ->
            val raw = store.read(path) ?: return@mapNotNull null
            if (PackSeal.isSealed(raw)) {
                val meta = PackSeal.metadata(raw) ?: return@mapNotNull null
                PackFile(meta.id, meta.name, raw, true)
            } else {
                val pack = runCatching { AppJson.decodeFromString<WorldPack>(raw) }.getOrNull()
                    ?: return@mapNotNull null
                PackFile(pack.id, pack.name, raw, false)
            }
        }
    }

    suspend fun customPacks(): List<WorldPack> =
        customPackFiles().mapNotNull { file ->
            if (file.sealed) {
                PackSeal.open(file.raw)
            } else {
                runCatching { AppJson.decodeFromString<WorldPack>(file.raw) }.getOrNull()
            }
        }

    suspend fun allPacks(): List<WorldPack> {
        val bundled = bundledPacks()
        val custom = customPacks()
        val customIds = custom.map { it.id }.toSet()
        return bundled.filter { it.id !in customIds } + custom
    }

    suspend fun savePack(pack: WorldPack) {
        if (pack.sealed) {
            throw IllegalStateException("受保护的世界包只能使用，不能修改或重新导出明文")
        }
        val path = "packs/${pack.id}.json"
        val existing = store.read(path)
        if (existing != null && PackSeal.isSealed(existing)) {
            throw IllegalStateException("「${pack.name}」是加密导入的受保护世界包，不能覆盖")
        }
        store.write(path, PrettyJson.encodeToString(WorldPack.serializer(), pack.copy(sealed = false)))
    }

    /** 导入加密包：原样保存密文，只在内存中解密使用。 */
    suspend fun saveSealedPack(raw: String): WorldPack {
        val trimmed = raw.trim()
        val pack = PackSeal.open(trimmed)
            ?: throw IllegalArgumentException("加密世界包损坏、版本不兼容或校验失败")
        if (pack.id.isBlank()) throw IllegalArgumentException("加密世界包缺少 id")
        val validation = pack.validate()
        if (!validation.ok) throw IllegalArgumentException(validation.errors.joinToString("；"))
        store.write("packs/${pack.id}.json", trimmed)
        return pack
    }

    /** 云同步恢复：原始 JSON 或密文封装都能落盘。 */
    suspend fun importPackRaw(raw: String): WorldPack? {
        val trimmed = raw.trim()
        return if (PackSeal.isSealed(trimmed)) {
            runCatching { saveSealedPack(trimmed) }.getOrNull()
        } else {
            val pack = runCatching { AppJson.decodeFromString<WorldPack>(trimmed) }.getOrNull()
                ?: return null
            if (runCatching { savePack(pack) }.isSuccess) pack else null
        }
    }

    suspend fun deletePack(id: String) {
        store.delete("packs/$id.json")
    }

    suspend fun isCustomPack(id: String): Boolean = store.exists("packs/$id.json")

    suspend fun listSaves(): List<SaveMeta> {
        val files = store.list("saves/").filter { it.endsWith(".json") }
        return files.mapNotNull { path ->
            val raw = store.read(path) ?: return@mapNotNull null
            runCatching {
                val save = AppJson.decodeFromString<SaveGame>(raw)
                SaveMeta(
                    id = save.id,
                    packId = save.packId,
                    packName = save.packName,
                    title = save.title,
                    updatedAt = save.updatedAt,
                    turnCount = save.turns.size,
                    finished = save.ending != null,
                    providerId = save.providerId,
                    narrativeLength = save.narrativeLength,
                    totalTokens = save.usage.totalTokens,
                    cachedTokens = save.usage.cachedTokens,
                    cacheInputTokens = save.usage.cacheInputTokens,
                )
            }.getOrNull()
        }.sortedByDescending { it.updatedAt }
    }

    suspend fun loadSave(id: String): SaveGame? {
        val raw = store.read("saves/$id.json") ?: return null
        return runCatching { AppJson.decodeFromString<SaveGame>(raw) }.getOrNull()
    }

    suspend fun saveGame(save: SaveGame) {
        store.write("saves/${save.id}.json", AppJson.encodeToString(SaveGame.serializer(), save))
    }

    suspend fun deleteSave(id: String) {
        store.delete("saves/$id.json")
    }

    suspend fun allSaves(): List<SaveGame> {
        return store.list("saves/").filter { it.endsWith(".json") }.mapNotNull { path ->
            store.read(path)?.let { runCatching { AppJson.decodeFromString<SaveGame>(it) }.getOrNull() }
        }
    }

    suspend fun exportBundle(includeSettings: Boolean = true): String {
        val settings = if (includeSettings) loadSettings() else null
        val files = customPackFiles()
        val bundle = ExportBundle(
            exportedAt = com.novelgame.ai.core.util.nowMillis(),
            settings = settings,
            packs = files.filter { !it.sealed }.mapNotNull { file ->
                runCatching { AppJson.decodeFromString<WorldPack>(file.raw) }.getOrNull()
            },
            sealedPacks = files.filter { it.sealed }.map { it.raw },
            saves = allSaves(),
        )
        return PrettyJson.encodeToString(ExportBundle.serializer(), bundle)
    }

    suspend fun importBundle(text: String, includeSettings: Boolean = true): ImportResult {
        val errors = mutableListOf<String>()
        val bundle = runCatching { AppJson.decodeFromString<ExportBundle>(text) }.getOrElse {
            return ImportResult(0, 0, false, listOf("无法解析数据包：${it.message?.take(120) ?: "格式错误"}"))
        }
        var packCount = 0
        var saveCount = 0
        bundle.packs.forEach { pack ->
            if (pack.id.isBlank() || pack.name.isBlank()) {
                errors += "跳过无效世界包"
            } else {
                runCatching { savePack(pack) }.onSuccess { packCount++ }.onFailure {
                    errors += "世界包 ${pack.name} 导入失败"
                }
            }
        }
        bundle.sealedPacks.forEach { raw ->
            runCatching { saveSealedPack(raw) }.onSuccess { packCount++ }.onFailure {
                errors += "加密世界包导入失败：${it.message?.take(80) ?: "格式错误"}"
            }
        }
        bundle.saves.forEach { save ->
            if (save.id.isBlank() || save.packId.isBlank()) {
                errors += "跳过无效存档"
            } else {
                runCatching { saveGame(save) }.onSuccess { saveCount++ }.onFailure {
                    errors += "存档 ${save.title} 导入失败"
                }
            }
        }
        val settingsImported = if (includeSettings && bundle.settings != null) {
            runCatching { saveSettings(bundle.settings!!) }.isSuccess
        } else false
        return ImportResult(packCount, saveCount, settingsImported, errors)
    }
}
