package com.example.data

/**
 * Small in-memory cache for values that are read often and change rarely.
 *
 * Entries expire after [ttlMillis] and the cache keeps at most [maxEntries] entries,
 * evicting the least recently used one. Call [clear] whenever the underlying data
 * changes so a stale value can never be served after an edit, a restore or a reload.
 *
 * [clock] is injectable so the expiry rules can be unit tested without waiting.
 */
class ExpiringCache<K : Any, V : Any>(
    private val ttlMillis: Long,
    private val maxEntries: Int = 128,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private class Entry<V>(val value: V, val storedAtMillis: Long)

    private val entries = object : LinkedHashMap<K, Entry<V>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Entry<V>>): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(key: K): V? {
        val entry = entries[key] ?: return null
        if (clock() - entry.storedAtMillis >= ttlMillis) {
            entries.remove(key)
            return null
        }
        return entry.value
    }

    @Synchronized
    fun put(key: K, value: V) {
        entries[key] = Entry(value, clock())
    }

    @Synchronized
    fun getOrPut(key: K, compute: () -> V): V {
        get(key)?.let { return it }
        val computed = compute()
        put(key, computed)
        return computed
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    @Synchronized
    fun size(): Int = entries.size
}
