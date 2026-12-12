package il.soulSalttrader.shabbattimes.infrastructure.cache.store

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheEntry
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheKey
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * LRU store.
 * The map's iteration order is the recency order: the first key is the least recently used.
 * */
class InMemoryCacheStore<V : Any>(private val maxEntries: Int) : CacheStore<V> {
    init {
        require(maxEntries > 0) { "maxEntries must be positive, was $maxEntries" }
    }

    private val mutex = Mutex()
    private val entries = LinkedHashMap<String, CacheEntry<V>>()

    override suspend fun find(key: CacheKey): CacheEntry<V>? = mutex.withLock {
        // re-inserting marks the entry as the most recently used
        entries.remove(key.value)?.also { entries[key.value] = it }
    }

    override suspend fun upsert(key: CacheKey, entry: CacheEntry<V>) {
        mutex.withLock {
            val existing = entries[key.value]
            // a rejected write is not a use, so it does not touch the recency order
            if (existing != null && existing.createdAt > entry.createdAt) return@withLock

            // removing first moves a replaced key to the recent end and means a replacement never evicts anything
            entries.remove(key.value)
            entries[key.value] = entry
            if (entries.size > maxEntries) {
                entries.remove(entries.keys.first())
            }
        }
    }
}
