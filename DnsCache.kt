package com.madblocker.dns

import android.util.LruCache

class DnsCache(maxEntries: Int = 512) {
    private data class CacheEntry(
        val response: ByteArray,
        val expiresAtMs: Long
    )

    private val cache = LruCache<String, CacheEntry>(maxEntries)

    fun get(domain: String, qType: Int, txId: Int): ByteArray? {
        val key = "$domain:$qType"
        val entry = cache.get(key) ?: return null
        if (System.currentTimeMillis() > entry.expiresAtMs) {
            cache.remove(key)
            return null
        }
        val copy = entry.response.copyOf()
        if (copy.size >= 2) {
            copy[0] = ((txId shr 8) and 0xFF).toByte()
            copy[1] = (txId and 0xFF).toByte()
        }
        return copy
    }

    fun put(domain: String, qType: Int, response: ByteArray, ttlSeconds: Int) {
        if (response.size < 12) return
        val key = "$domain:$qType"
        val expiresAt = System.currentTimeMillis() + (ttlSeconds.coerceIn(10, 3600) * 1000L)
        cache.put(key, CacheEntry(response.copyOf(), expiresAt))
    }

    fun clear() {
        cache.evictAll()
    }
}
