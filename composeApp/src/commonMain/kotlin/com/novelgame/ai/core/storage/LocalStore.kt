package com.novelgame.ai.core.storage

/**
 * 极简路径式本地存储。三端实现：
 * - 桌面 / 安卓：应用数据目录下的普通文件
 * - 网页：IndexedDB 键值
 *
 * 所有路径使用 '/' 分隔，例如 "saves/s_123.json"。
 */
interface LocalStore {
    suspend fun read(path: String): String?
    suspend fun write(path: String, content: String)
    suspend fun delete(path: String)
    suspend fun exists(path: String): Boolean
    suspend fun list(prefix: String): List<String>
}

class MemoryStore : LocalStore {
    private val map = mutableMapOf<String, String>()

    override suspend fun read(path: String): String? = map[path]
    override suspend fun write(path: String, content: String) {
        map[path] = content
    }

    override suspend fun delete(path: String) {
        map.remove(path)
    }

    override suspend fun exists(path: String): Boolean = map.containsKey(path)
    override suspend fun list(prefix: String): List<String> = map.keys.filter { it.startsWith(prefix) }.sorted()
}
