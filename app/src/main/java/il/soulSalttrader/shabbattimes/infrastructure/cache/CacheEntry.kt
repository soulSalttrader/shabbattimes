package il.soulSalttrader.shabbattimes.infrastructure.cache

import kotlin.time.Instant

/**
 * A stored value with the timestamps the cache needs to judge it.
 *
 * @property createdAt when the request that produced [value] STARTED, not when it finished, so a response that was
 * in flight during an invalidation can never look newer than the invalidation.
 * @property expiresAt end of freshness. An expired entry is not removed: it stays available as a fallback.
 */
data class CacheEntry<out V : Any>(
    val value: V,
    val createdAt: Instant,
    val expiresAt: Instant,
)
