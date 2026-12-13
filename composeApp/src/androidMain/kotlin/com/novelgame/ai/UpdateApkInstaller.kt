package com.novelgame.ai

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 应用内下载 APK 并调用系统安装器。APK 放在 cacheDir，通过 FileProvider 授权读取。
 */
suspend fun downloadAndInstallApk(
    activity: MainActivity,
    url: String,
    fileName: String,
    onProgress: (Float) -> Unit,
): String = withContext(Dispatchers.IO) {
    val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "xujie-update.apk" }
    val target = File(activity.cacheDir, safeName)
    if (target.exists()) target.delete()

    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 30_000
        readTimeout = 300_000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "Xujie-Updater")
    }
    try {
        val code = connection.responseCode
        if (code !in 200..299) throw IllegalStateException("下载失败：HTTP $code")
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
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
    } finally {
        connection.disconnect()
    }
    onProgress(1f)

    withContext(Dispatchers.Main) {
        val uri: Uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            target,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(intent)
    }
    "APK 已下载，正在打开系统安装器；请按提示确认安装。"
}
