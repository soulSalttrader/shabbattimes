package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheResult
import il.soulSalttrader.shabbattimes.infrastructure.cache.ReadThroughCache
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesCacheControl
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository

internal class CachedSolarTimesRepository(
    private val delegate: SolarTimesRepository,
    private val cache: ReadThroughCache<SolarTimes>,
    private val keyStrategy: SolarTimesCacheKeyStrategy,
) : SolarTimesRepository, SolarTimesCacheControl {

    override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> {
        val key = keyStrategy.keyFor(query)

        // built from the key alone, so the remote request always matches the cache key;
        // a new query field fails to compile here until it is part of the key
        val result = cache.getOrLoad(key) {
            delegate.getSolarTimes(
                SolarTimesQuery(date = key.date, coordinates = key.coordinates, timeZone = key.timeZone),
            )
        }

        return when (result) {
            is CacheResult.Fresh -> NetworkResult.Success(result.value)
            // silent fallback by design; pull-to-refresh will read the Stale marker when it must tell the user
            is CacheResult.Stale -> NetworkResult.Success(result.value)
            is CacheResult.Failed -> NetworkResult.Failure(result.cause)
        }
    }

    override fun invalidate() = cache.invalidate()
}
