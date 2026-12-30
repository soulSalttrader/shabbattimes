package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheResult.Failed
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheResult.Fresh
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheResult.Stale
import il.soulSalttrader.shabbattimes.infrastructure.cache.ReadThroughCache
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Loaded
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesCacheControl
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository

internal class CachedSolarTimesRepository(
    private val delegate: SolarTimesRepository,
    private val cache: ReadThroughCache<SolarTimes>,
    private val keyStrategy: SolarTimesCacheKeyStrategy,
) : SolarTimesLookup, SolarTimesCacheControl {

    override suspend fun lookUp(query: SolarTimesQuery): NetworkResult<Loaded<SolarTimes>> {
        val key = keyStrategy.keyFor(query)

        // built from the key alone, so the remote request always matches the cache key;
        // a new query field fails to compile here until it is part of the key
        val result = cache.getOrLoad(key) {
            delegate.getSolarTimes(
                query = SolarTimesQuery(
                    date = key.date,
                    coordinates = key.coordinates,
                    timeZone = key.timeZone,
                )
            )
        }

        return when (result) {
            is Fresh -> NetworkResult.Success(Loaded(result.value, Freshness.Fresh))
            is Stale -> NetworkResult.Success(Loaded(result.value, Freshness.Stale(result.refreshFailure)))
            is Failed -> NetworkResult.Failure(result.cause)
        }
    }

    override fun invalidate() = cache.invalidate()
}
