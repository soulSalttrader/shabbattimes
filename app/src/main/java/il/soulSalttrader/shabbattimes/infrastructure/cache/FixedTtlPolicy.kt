package il.soulSalttrader.shabbattimes.infrastructure.cache

import kotlin.time.Duration

class FixedTtlPolicy(private val timeToLive: Duration) : TtlPolicy {
    init {
        require(timeToLive.isPositive() && timeToLive.isFinite()) {
            "timeToLive must be positive and finite, was $timeToLive"
        }
    }

    override fun timeToLiveFor(key: CacheKey): Duration = timeToLive
}
