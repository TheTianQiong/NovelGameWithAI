package com.novelgame.ai.core.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 桌面与安卓通用：以应用数据目录为根的文件存储。
 */
class FileStore(baseDir: String) : LocalStore {
    private val root = File(baseDir, "data")
    private val mutex = Mutex()

    private fun resolve(path: String): File {
        val clean = path.replace('\\', '/').trim('/')
        require(!clean.contains("..")) { "非法路径: $path" }
        return File(root, clean)
    }

    override suspend fun read(path: String): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = resolve(path)
            if (!f.isFile) null else f.readText(Charsets.UTF_8)
        }
    }

    override suspend fun write(path: String, content: String): Unit = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = resolve(path)
            f.parentFile?.mkdirs()
            f.writeText(content, Charsets.UTF_8)
        }
    }

    override suspend fun delete(path: String): Unit = withContext(Dispatchers.IO) {
        mutex.withLock { resolve(path).delete() }
    }

    override suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock { resolve(path).isFile }
    }

    override suspend fun list(prefix: String): List<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val clean = prefix.replace('\\', '/').trim('/')
            val base = File(root, clean)
            if (!base.exists()) return@withLock emptyList()
            val files = if (base.isFile) listOf(base) else base.walkTopDown().filter { it.isFile }.toList()
            files.map { it.relativeTo(root).path.replace('\\', '/') }.sorted()
        }
    }
}
