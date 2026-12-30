package il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Loaded
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository

internal fun fresh(data: SolarTimes): NetworkResult<Loaded<SolarTimes>> =
    NetworkResult.Success(Loaded(data, Freshness.Fresh))

internal fun stale(data: SolarTimes, cause: Throwable?): NetworkResult<Loaded<SolarTimes>> =
    NetworkResult.Success(Loaded(data, Freshness.Stale(cause)))

/** Adapts a plain source for tests that don't care about freshness. */
internal fun SolarTimesRepository.asFreshLookup(): SolarTimesLookup = SolarTimesLookup { query ->
    when (val result = getSolarTimes(query)) {
        is NetworkResult.Success -> NetworkResult.Success(Loaded(result.data, Freshness.Fresh))
        is NetworkResult.Failure -> result
    }
}
