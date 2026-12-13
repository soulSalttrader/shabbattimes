package il.soulSalttrader.shabbattimes.infrastructure.cache

import kotlin.time.Duration

fun interface TtlPolicy {
    fun timeToLiveFor(key: CacheKey): Duration
}
