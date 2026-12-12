package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.network.NetworkResult
import kotlinx.coroutines.CancellationException
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Cache-first: serves a fresh entry, otherwise calls the loader, stores a success and returns it.
 * Failures are never stored. When a reload fails, an old entry is served as [CacheResult.Stale].
 * Cache problems (store errors) never fail the request; cancellation is always rethrown.
 */
class ReadThroughCache<V : Any>(
    private val store: CacheStore<V>,
    private val ttlPolicy: TtlPolicy,
    private val clock: Clock,
    private val onStoreError: (operation: String, cause: Exception) -> Unit = { _, _ -> },
) {
    // In memory on purpose: after a process restart nothing is invalidated,
    // and stored entries stay valid until their TTL.
    @Volatile
    private var invalidatedAt: Instant = Instant.DISTANT_PAST

    /** Marks every entry stored so far as needing a reload. Old values stay available as a fallback. */
    fun invalidate() {
        invalidatedAt = clock.now()
    }

    suspend fun getOrLoad(key: CacheKey, load: suspend () -> NetworkResult<V>): CacheResult<V> {
        val requestedAt = clock.now() // taken before the load, see CacheEntry.createdAt
        val cached = softFail("find") { store.find(key) }

        if (cached != null && cached.isFreshAt(requestedAt)) {
            return CacheResult.Fresh(cached.value)
        }

        return when (val loaded = load()) {
            is NetworkResult.Success -> {
                softFail("upsert") {
                    store.upsert(
                        key,
                        CacheEntry(
                            value = loaded.data,
                            createdAt = requestedAt,
                            expiresAt = requestedAt + ttlPolicy.timeToLiveFor(key),
                        ),
                    )
                }
                CacheResult.Fresh(loaded.data)
            }

            is NetworkResult.Failure ->
                cached?.let { CacheResult.Stale(it.value, loaded.cause) } ?: CacheResult.Failed(loaded.cause)
        }
    }

    // strict ">": an entry created at the very instant of an invalidation counts as invalidated
    private fun CacheEntry<V>.isFreshAt(now: Instant): Boolean = createdAt > invalidatedAt && now < expiresAt

    private inline fun <T> softFail(operation: String, block: () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onStoreError(operation, e)
            null
        }
}
