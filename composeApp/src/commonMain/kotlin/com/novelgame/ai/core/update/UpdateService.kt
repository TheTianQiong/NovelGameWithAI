package com.novelgame.ai.core.update

import com.novelgame.ai.core.BuildInfo
import com.novelgame.ai.core.model.UpdateSettings
import com.novelgame.ai.core.net.HttpTransport
import com.novelgame.ai.core.util.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class UpdateInfo(
    val tag: String,
    val name: String,
    val channel: String,
    val notes: String,
    val pageUrl: String,
    val assetName: String?,
    val assetUrl: String?,
    val downloadUrl: String?,
    val prerelease: Boolean,
)

data class UpdateResult(
    val ok: Boolean,
    val message: String,
    val info: UpdateInfo? = null,
    val newer: Boolean = false,
)

internal data class SemVer(val major: Int, val minor: Int, val patch: Int, val build: Long) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return build.compareTo(other.build)
    }
}

private data class Release(
    val tag: String,
    val name: String,
    val notes: String,
    val pageUrl: String,
    val prerelease: Boolean,
    val assets: List<Asset>,
) {
    val version: SemVer?
        get() = parseVersion(tag) ?: parseVersion(name)
}

private data class Asset(val name: String, val url: String)

/**
 * 通过 GitHub Releases 检查更新。国内网络可开启加速前缀（默认 ghfast.top），
 * 会同时尝试直连与加速链接。
 */
class UpdateService(private val http: HttpTransport) {

    suspend fun check(cfg: UpdateSettings, platform: String): UpdateResult {
        val repo = cfg.repo.trim().trim('/').ifBlank { "TheTianQiong/NovelGameWithAI" }
        val api = "https://api.github.com/repos/$repo/releases?per_page=30"
        val urls = buildList {
            add(api)
            if (cfg.useAcceleration) accelerate(cfg.accelerator, api)?.let { add(it) }
        }.distinct()

        var lastError = ""
        for (url in urls) {
            val res = http.request(
                method = "GET",
                url = url,
                headers = mapOf(
                    "Accept" to "application/vnd.github+json",
                    "User-Agent" to "Xujie-Updater/${BuildInfo.VERSION}",
                ),
            )
            if (!res.ok) {
                lastError = res.error ?: "HTTP ${res.code}"
                continue
            }
            val parsed = runCatching { parseReleases(res.body) }
            if (parsed.isFailure) {
                lastError = "更新数据解析失败：${parsed.exceptionOrNull()?.message ?: "格式错误"}"
                continue
            }
            val releases = parsed.getOrThrow()
            val info = select(releases, cfg, platform)
                ?: return UpdateResult(false, "仓库中没有找到可用的 Release（或该渠道暂无版本）")
            val current = parseVersion(BuildInfo.DISPLAY)
            val newer = current == null || info.first > current
            val infoValue = info.second
            return UpdateResult(
                ok = true,
                message = if (newer) "发现新版本 ${infoValue.tag}" else "当前已是最新版本",
                info = infoValue,
                newer = newer,
            )
        }
        return UpdateResult(false, "检查更新失败：${lastError.ifBlank { "网络不可达" }}")
    }

    private fun select(releases: List<Release>, cfg: UpdateSettings, platform: String): Pair<SemVer, UpdateInfo>? {
        val stableOnly = cfg.channel != "beta"
        return releases
            .asSequence()
            .filter { !it.prerelease || !stableOnly }
            .mapNotNull { rel -> rel.version?.let { rel to it } }
            .maxByOrNull { it.second }
            ?.let { (rel, version) ->
                val asset = pickAsset(rel.assets, platform)
                val acceleratedAsset = if (cfg.useAcceleration) {
                    accelerate(cfg.accelerator, asset?.url)
                } else asset?.url
                val page = if (cfg.useAcceleration) {
                    accelerate(cfg.accelerator, rel.pageUrl) ?: rel.pageUrl
                } else rel.pageUrl
                version to UpdateInfo(
                    tag = rel.tag,
                    name = rel.name.ifBlank { rel.tag },
                    channel = if (rel.prerelease) "beta" else "stable",
                    notes = rel.notes.take(1600),
                    pageUrl = page,
                    assetName = asset?.name,
                    assetUrl = asset?.url,
                    downloadUrl = acceleratedAsset,
                    prerelease = rel.prerelease,
                )
            }
    }

    private fun parseReleases(body: String): List<Release> {
        val arr: JsonArray = AppJson.parseToJsonElement(body).jsonArray
        return arr.mapNotNull { element ->
            val obj: JsonObject = element.jsonObject
            if (obj["draft"]?.jsonPrimitive?.contentOrNull == "true") return@mapNotNull null
            val assets = obj["assets"]?.jsonArray?.mapNotNull { a ->
                val ao = a.jsonObject
                val name = ao["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = ao["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                Asset(name, url)
            }.orEmpty()
            Release(
                tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                notes = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                pageUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                prerelease = obj["prerelease"]?.jsonPrimitive?.contentOrNull == "true",
                assets = assets,
            )
        }
    }

    private fun pickAsset(assets: List<Asset>, platform: String): Asset? {
        val p = platform.lowercase()
        return when {
            p.contains("android") -> assets.firstOrNull { it.name.endsWith(".apk", true) }
            p.contains("windows") -> assets.firstOrNull {
                val n = it.name.lowercase()
                n.contains("windows") && (n.endsWith(".zip") || n.endsWith(".exe") || n.endsWith(".msi"))
            }
            else -> assets.firstOrNull {
                val n = it.name.lowercase()
                n.contains("web") && n.endsWith(".zip")
            }
        }
    }

    private fun accelerate(prefix: String, url: String?): String? {
        if (url.isNullOrBlank()) return null
        val p = prefix.trim()
        if (p.isBlank() || url.startsWith(p)) return url
        return p.trimEnd('/') + "/" + url
    }
}

private val VERSION_RE = Regex("""v?(\d+)\.(\d+)\.(\d+)(?:[^\d]*(\d{10,14}))?""")

internal fun parseVersion(raw: String): SemVer? {
    val m = VERSION_RE.find(raw) ?: return null
    return SemVer(
        major = m.groupValues[1].toIntOrNull() ?: return null,
        minor = m.groupValues[2].toIntOrNull() ?: return null,
        patch = m.groupValues[3].toIntOrNull() ?: return null,
        build = m.groupValues.getOrNull(4)?.toLongOrNull() ?: 0L,
    )
}
