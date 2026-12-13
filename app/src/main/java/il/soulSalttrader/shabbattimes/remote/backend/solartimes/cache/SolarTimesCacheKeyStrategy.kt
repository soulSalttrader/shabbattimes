package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.model.SolarTimesQuery

internal fun interface SolarTimesCacheKeyStrategy {
    fun keyFor(query: SolarTimesQuery): SolarTimesCacheKey
}
