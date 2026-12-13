package il.soulSalttrader.shabbattimes.infrastructure.cache.store

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheEntry
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheKey
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheStore

internal class ThrowingCacheStore<V : Any>(
    private val delegate: CacheStore<V> = InMemoryCacheStore(maxEntries = 16),
) : CacheStore<V> {
    var findFailure: Exception? = null
    var upsertFailure: Exception? = null

    override suspend fun find(key: CacheKey): CacheEntry<V>? {
        findFailure?.let { throw it }
        return delegate.find(key)
    }

    override suspend fun upsert(key: CacheKey, entry: CacheEntry<V>) {
        upsertFailure?.let { throw it }
        delegate.upsert(key, entry)
    }
}
