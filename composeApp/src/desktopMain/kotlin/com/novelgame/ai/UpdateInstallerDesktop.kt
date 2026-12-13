package com.novelgame.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.time.Duration
import java.util.zip.ZipInputStream
import kotlin.system.exitProcess

/**
 * 桌面应用内更新：
 * - 打包运行时：下载 ZIP、解压，写 PowerShell 脚本，退出后覆盖应用目录并重启。
 * - 开发运行（无 jpackage.app-path）：保存 ZIP 到下载目录，避免覆盖源码目录。
 */
suspend fun downloadAndInstallDesktop(
    url: String,
    fileName: String,
    onProgress: (Float) -> Unit,
): String = withContext(Dispatchers.IO) {
    val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Xujie-update.zip" }
    val work = Files.createTempDirectory("xujie-update-").toFile()
    val zipFile = File(work, safeName)
    val client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.ALWAYS)
        .connectTimeout(Duration.ofSeconds(30))
        .build()
    val request = HttpRequest.newBuilder(URI(url))
        .timeout(Duration.ofMinutes(10))
        .header("User-Agent", "Xujie-Updater")
        .GET()
        .build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
    if (response.statusCode() !in 200..299) {
        throw IllegalStateException("下载失败：HTTP ${response.statusCode()}")
    }
    val total = response.headers().firstValueAsLong("Content-Length").orElse(-1L)
    response.body().use { input ->
        FileOutputStream(zipFile).use { output ->
            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
                downloaded += read
                if (total > 0) onProgress((downloaded.toDouble() / total).toFloat().coerceIn(0f, 1f))
            }
            output.flush()
        }
    }
    onProgress(1f)

    val packaged = System.getProperty("jpackage.app-path")
        ?.let { File(it) }
        ?.takeIf { it.isFile }
    val appDir = packaged?.parentFile
    if (appDir == null || !File(appDir, "XujieNovelGame.exe").isFile) {
        val downloads = File(System.getProperty("user.home"), "Downloads")
            .takeIf { it.isDirectory }
            ?: File(System.getProperty("java.io.tmpdir"))
        val target = File(downloads, safeName)
        zipFile.copyTo(target, overwrite = true)
        zipFile.delete()
        return@withContext "更新包已下载到 ${target.absolutePath}；开发运行模式不会自动覆盖，请解压到应用目录。"
    }

    val extractDir = File(work, "app")
    extractDir.mkdirs()
    unzip(zipFile, extractDir)
    if (!File(extractDir, "XujieNovelGame.exe").isFile) {
        throw IllegalStateException("更新包结构不正确：缺少 XujieNovelGame.exe")
    }
    val script = File(work, "update.ps1")
    val exe = File(appDir, "XujieNovelGame.exe").absolutePath
    script.writeText(
        """
        ${'$'}ErrorActionPreference = 'Stop'
        try { Wait-Process -Id ${ProcessHandle.current().pid()} -Timeout 60 -ErrorAction SilentlyContinue } catch {}
        Start-Sleep -Milliseconds 700
        ${'$'}copied = ${'$'}false
        for (${'$'}i = 0; ${'$'}i -lt 10; ${'$'}i++) {
            try {
                Copy-Item -Path '${ps(extractDir.absolutePath)}\*' -Destination '${ps(appDir.absolutePath)}' -Recurse -Force
                ${'$'}copied = ${'$'}true
                break
            } catch {
                Start-Sleep -Seconds 1
            }
        }
        try { Start-Process -FilePath '${ps(exe)}' } catch {}
        Start-Sleep -Seconds 2
        Remove-Item -LiteralPath '${ps(work.absolutePath)}' -Recurse -Force -ErrorAction SilentlyContinue
        """.trimIndent(),
        Charsets.UTF_8,
    )
    ProcessBuilder(
        "powershell.exe",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        script.absolutePath,
    ).redirectErrorStream(true).start()
    delay(500)
    exitProcess(0)
}

private fun unzip(zip: File, targetDir: File) {
    ZipInputStream(FileInputStream(zip)).use { zis ->
        while (true) {
            val entry = zis.nextEntry ?: break
            val target = File(targetDir, entry.name).canonicalFile
            if (!target.path.startsWith(targetDir.canonicalPath + File.separator) &&
                target.canonicalPath != targetDir.canonicalPath
            ) {
                throw IllegalStateException("更新包路径非法：${entry.name}")
            }
            if (entry.isDirectory) {
                target.mkdirs()
            } else {
                target.parentFile?.mkdirs()
                FileOutputStream(target).use { out -> zis.copyTo(out) }
            }
            zis.closeEntry()
        }
    }
}

private fun ps(path: String): String = path.replace("'", "''")
