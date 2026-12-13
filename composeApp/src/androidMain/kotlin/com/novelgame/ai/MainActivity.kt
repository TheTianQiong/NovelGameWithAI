package com.novelgame.ai

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.novelgame.ai.app.AppEnv
import com.novelgame.ai.core.net.JvmHttp
import com.novelgame.ai.core.storage.FileStore
import com.novelgame.ai.core.util.installCrashHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashHandler()
        enableEdgeToEdge()
        val systemInfo = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " +
            "${Build.MANUFACTURER} ${Build.MODEL}"
        setContent {
            App(
                AppEnv(
                    store = FileStore(filesDir.absolutePath),
                    http = JvmHttp(),
                    platformName = "Android",
                    dataDir = filesDir.absolutePath,
                    systemInfo = systemInfo,
                    openUrl = { url ->
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    installUpdate = { url, fileName, onProgress ->
                        downloadAndInstallApk(this, url, fileName, onProgress)
                    },
                    exitApp = { finishAffinity() },
                )
            )
        }
    }
}
