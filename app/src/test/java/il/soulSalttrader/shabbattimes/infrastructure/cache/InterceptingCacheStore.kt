package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.store.InMemoryCacheStore

/** Runs [beforeUpsert] right before each write reaches [delegate], to simulate what happens in that window. */
internal class InterceptingCacheStore<V : Any>(
    val delegate: CacheStore<V> = InMemoryCacheStore(maxEntries = 16),
) : CacheStore<V> {
    var beforeUpsert: suspend (CacheKey, CacheEntry<V>) -> Unit = { _, _ -> }

    override suspend fun find(key: CacheKey): CacheEntry<V>? = delegate.find(key)

    override suspend fun upsert(key: CacheKey, entry: CacheEntry<V>) {
        beforeUpsert(key, entry)
        delegate.upsert(key, entry)
    }
}
