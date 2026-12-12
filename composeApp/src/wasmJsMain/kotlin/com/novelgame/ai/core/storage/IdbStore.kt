package com.novelgame.ai.core.storage

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlin.JsFun
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 浏览器 IndexedDB 存储。数据库名 novelgame，object store 名 kv。
 */
class IdbStore : LocalStore {

    override suspend fun read(path: String): String? = suspendCancellableCoroutine { cont ->
        idbGet(
            path,
            { v -> if (cont.isActive) cont.resume(v.ifEmpty { null }) },
            { e -> if (cont.isActive) cont.resumeWithException(IllegalStateException(e)) },
        )
    }

    override suspend fun write(path: String, content: String): Unit = suspendCancellableCoroutine { cont ->
        idbSet(
            path,
            content,
            { if (cont.isActive) cont.resume(Unit) },
            { e -> if (cont.isActive) cont.resumeWithException(IllegalStateException(e)) },
        )
    }

    override suspend fun delete(path: String): Unit = suspendCancellableCoroutine { cont ->
        idbDelete(
            path,
            { if (cont.isActive) cont.resume(Unit) },
            { e -> if (cont.isActive) cont.resumeWithException(IllegalStateException(e)) },
        )
    }

    override suspend fun exists(path: String): Boolean = suspendCancellableCoroutine { cont ->
        idbExists(
            path,
            { v -> if (cont.isActive) cont.resume(v) },
            { e -> if (cont.isActive) cont.resumeWithException(IllegalStateException(e)) },
        )
    }

    override suspend fun list(prefix: String): List<String> = suspendCancellableCoroutine { cont ->
        idbList(
            prefix,
            { keysJson ->
                if (cont.isActive) {
                    val arr = Json.decodeFromString<List<String>>(keysJson)
                    cont.resume(arr)
                }
            },
            { e -> if (cont.isActive) cont.resumeWithException(IllegalStateException(e)) },
        )
    }
}

@JsFun(
    """
    (key, value, onOk, onErr) => {
        const req = indexedDB.open('novelgame', 1);
        req.onupgradeneeded = () => {
            const db = req.result;
            if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        };
        req.onerror = () => onErr(String(req.error));
        req.onsuccess = () => {
            const db = req.result;
            const tx = db.transaction('kv', 'readwrite');
            tx.objectStore('kv').put(value, key);
            tx.oncomplete = () => { db.close(); onOk(); };
            tx.onerror = () => onErr(String(tx.error));
        };
    }
    """
)
external fun idbSet(key: String, value: String, onOk: () -> Unit, onErr: (String) -> Unit)

@JsFun(
    """
    (key, onOk, onErr) => {
        const req = indexedDB.open('novelgame', 1);
        req.onupgradeneeded = () => {
            const db = req.result;
            if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        };
        req.onerror = () => onErr(String(req.error));
        req.onsuccess = () => {
            const db = req.result;
            const tx = db.transaction('kv', 'readonly');
            const get = tx.objectStore('kv').get(key);
            get.onsuccess = () => onOk(get.result == null ? '' : String(get.result));
            get.onerror = () => onErr(String(get.error));
        };
    }
    """
)
external fun idbGet(key: String, onOk: (String) -> Unit, onErr: (String) -> Unit)

@JsFun(
    """
    (key, onOk, onErr) => {
        const req = indexedDB.open('novelgame', 1);
        req.onupgradeneeded = () => {
            const db = req.result;
            if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        };
        req.onerror = () => onErr(String(req.error));
        req.onsuccess = () => {
            const db = req.result;
            const tx = db.transaction('kv', 'readwrite');
            tx.objectStore('kv').delete(key);
            tx.oncomplete = () => { db.close(); onOk(); };
            tx.onerror = () => onErr(String(tx.error));
        };
    }
    """
)
external fun idbDelete(key: String, onOk: () -> Unit, onErr: (String) -> Unit)

@JsFun(
    """
    (key, onOk, onErr) => {
        const req = indexedDB.open('novelgame', 1);
        req.onupgradeneeded = () => {
            const db = req.result;
            if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        };
        req.onerror = () => onErr(String(req.error));
        req.onsuccess = () => {
            const db = req.result;
            const tx = db.transaction('kv', 'readonly');
            const get = tx.objectStore('kv').getKey(key);
            get.onsuccess = () => onOk(get.result !== undefined);
            get.onerror = () => onErr(String(get.error));
        };
    }
    """
)
external fun idbExists(key: String, onOk: (Boolean) -> Unit, onErr: (String) -> Unit)

@JsFun(
    """
    (prefix, onOk, onErr) => {
        const req = indexedDB.open('novelgame', 1);
        req.onupgradeneeded = () => {
            const db = req.result;
            if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        };
        req.onerror = () => onErr(String(req.error));
        req.onsuccess = () => {
            const db = req.result;
            const tx = db.transaction('kv', 'readonly');
            const keysReq = tx.objectStore('kv').getAllKeys();
            keysReq.onsuccess = () => {
                const out = (keysReq.result || []).map(String).filter(k => k.startsWith(prefix)).sort();
                onOk(JSON.stringify(out));
            };
            keysReq.onerror = () => onErr(String(keysReq.error));
        };
    }
    """
)
external fun idbList(prefix: String, onOk: (String) -> Unit, onErr: (String) -> Unit)
