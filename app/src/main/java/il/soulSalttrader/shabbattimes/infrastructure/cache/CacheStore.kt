package il.soulSalttrader.shabbattimes.infrastructure.cache

/**
 * Keeps entries by key and knows nothing about time.
 * Unlike the backend's `findValid`, [find] also returns expired entries,
 * because the cache serves them as a fallback when a refetch fails.
 */
interface CacheStore<V : Any> {
    suspend fun find(key: CacheKey): CacheEntry<V>?
    suspend fun upsert(key: CacheKey, entry: CacheEntry<V>)
}
