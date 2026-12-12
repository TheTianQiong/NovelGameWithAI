package com.novelgame.ai.core.storage

import com.novelgame.ai.core.model.AppSettings
import com.novelgame.ai.core.model.ExportBundle
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.SaveMeta
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.PrettyJson
import com.novelgame.ai.data.BundledPacks

data class ImportResult(
    val packs: Int,
    val saves: Int,
    val settings: Boolean,
    val errors: List<String>,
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

    suspend fun customPacks(): List<WorldPack> {
        val files = store.list("packs/").filter { it.endsWith(".json") }
        return files.mapNotNull { path ->
            store.read(path)?.let { raw ->
                runCatching { AppJson.decodeFromString<WorldPack>(raw) }.getOrNull()
            }
        }
    }

    suspend fun allPacks(): List<WorldPack> {
        val bundled = bundledPacks()
        val custom = customPacks()
        val customIds = custom.map { it.id }.toSet()
        return bundled.filter { it.id !in customIds } + custom
    }

    suspend fun savePack(pack: WorldPack) {
        store.write("packs/${pack.id}.json", PrettyJson.encodeToString(WorldPack.serializer(), pack))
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
        val bundle = ExportBundle(
            exportedAt = com.novelgame.ai.core.util.nowMillis(),
            settings = settings,
            packs = customPacks(),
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
