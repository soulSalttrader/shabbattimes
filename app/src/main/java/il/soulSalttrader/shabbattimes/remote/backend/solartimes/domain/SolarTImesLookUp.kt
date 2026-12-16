package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult

/**
 * What the use cases read solar times from.
 * Unlike [SolarTimesRepository], which is the plain source, a lookup says whether the value is fresh or a fallback.
 */
fun interface SolarTimesLookup {
    suspend fun lookUp(query: SolarTimesQuery): NetworkResult<Loaded<SolarTimes>>
}
