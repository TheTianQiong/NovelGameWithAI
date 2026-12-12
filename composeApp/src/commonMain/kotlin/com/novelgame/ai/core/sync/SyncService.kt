package com.novelgame.ai.core.sync

import com.novelgame.ai.core.model.CloudSettings
import com.novelgame.ai.core.model.SaveRef
import com.novelgame.ai.core.model.SyncManifest
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.storage.GameRepository
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.nowMillis

data class SyncOutcome(
    val ok: Boolean,
    val message: String,
    val uploaded: Int = 0,
    val downloaded: Int = 0,
)

class SyncService(
    private val http: HttpTransport,
    private val repo: GameRepository,
) {

    private fun remote(cloud: CloudSettings): RemoteStore? = when (cloud.mode) {
        "webdav" -> {
            if (cloud.webdav.url.isBlank()) null
            else WebDavClient(http, cloud.webdav)
        }
        "s3" -> {
            if (cloud.s3.endpoint.isBlank() || cloud.s3.bucket.isBlank()) null
            else S3Client(http, cloud.s3)
        }
        else -> null
    }

    suspend fun test(cloud: CloudSettings): SyncOutcome {
        val r = remote(cloud) ?: return SyncOutcome(false, "请先选择同步方式并填写配置")
        return try {
            SyncOutcome(true, r.test())
        } catch (e: Exception) {
            SyncOutcome(false, e.message ?: "连接失败")
        }
    }

    suspend fun backup(cloud: CloudSettings): SyncOutcome {
        val r = remote(cloud) ?: return SyncOutcome(false, "请先选择同步方式并填写配置")
        return try {
            val saves = repo.allSaves()
            val packs = repo.customPacks()
            var uploaded = 0
            val saveRefs = mutableListOf<SaveRef>()
            for (save in saves) {
                r.put("saves/${save.id}.json", AppJson.encodeToString(SaveGame.serializer(), save))
                saveRefs += SaveRef(save.id, save.title, save.updatedAt)
                uploaded++
            }
            val packRefs = mutableListOf<SaveRef>()
            for (pack in packs) {
                r.put("packs/${pack.id}.json", AppJson.encodeToString(WorldPack.serializer(), pack))
                packRefs += SaveRef(pack.id, pack.name, nowMillis())
                uploaded++
            }
            val settings = repo.loadSettings().forSync()
            val settingsAt = nowMillis()
            r.put("settings.json", AppJson.encodeToString(com.novelgame.ai.core.model.AppSettings.serializer(), settings))
            uploaded++
            val manifest = SyncManifest(
                updatedAt = settingsAt,
                saves = saveRefs,
                packs = packRefs,
                settingsUpdatedAt = settingsAt,
            )
            r.put("manifest.json", AppJson.encodeToString(SyncManifest.serializer(), manifest))
            SyncOutcome(
                true,
                "已备份 $uploaded 个文件（${saves.size} 个存档，含用户设置，不含密钥）",
                uploaded = uploaded,
            )
        } catch (e: Exception) {
            SyncOutcome(false, "备份失败：${e.message ?: "未知错误"}")
        }
    }

    suspend fun restore(cloud: CloudSettings): SyncOutcome {
        val r = remote(cloud) ?: return SyncOutcome(false, "请先选择同步方式并填写配置")
        return try {
            val rawManifest = r.get("manifest.json")
                ?: return SyncOutcome(false, "云端没有找到备份清单，请先执行一次备份")
            val manifest = runCatching {
                AppJson.decodeFromString<SyncManifest>(rawManifest)
            }.getOrElse { return SyncOutcome(false, "备份清单损坏：${it.message?.take(100)}") }

            var downloaded = 0
            val localSaves = repo.allSaves().associateBy { it.id }
            for (ref in manifest.saves) {
                val local = localSaves[ref.id]
                if (local != null && local.updatedAt >= ref.updatedAt) continue
                val raw = r.get("saves/${ref.id}.json") ?: continue
                val save = runCatching { AppJson.decodeFromString<SaveGame>(raw) }.getOrNull() ?: continue
                repo.saveGame(save)
                downloaded++
            }

            val localPacks = repo.customPacks().associateBy { it.id }
            for (ref in manifest.packs) {
                if (localPacks.containsKey(ref.id)) continue
                val raw = r.get("packs/${ref.id}.json") ?: continue
                val pack = runCatching { AppJson.decodeFromString<WorldPack>(raw) }.getOrNull() ?: continue
                repo.savePack(pack)
                downloaded++
            }

            var settingsRestored = false
            if (manifest.settingsUpdatedAt > 0) {
                val rawSettings = r.get("settings.json")
                if (rawSettings != null) {
                    val remote = runCatching {
                        AppJson.decodeFromString<com.novelgame.ai.core.model.AppSettings>(rawSettings)
                    }.getOrNull()
                    if (remote != null) {
                        val merged = repo.loadSettings().mergeFromSync(remote)
                        repo.saveSettings(merged)
                        settingsRestored = true
                        downloaded++
                    }
                }
            }

            val message = when {
                downloaded == 0 -> "本地已是最新，无需恢复"
                settingsRestored -> "已恢复 $downloaded 个文件，并同步用户设置（密钥保留本机）"
                else -> "已恢复 $downloaded 个文件"
            }
            SyncOutcome(true, message, downloaded = downloaded)
        } catch (e: Exception) {
            SyncOutcome(false, "恢复失败：${e.message ?: "未知错误"}")
        }
    }
}
