package il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Loaded
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup

/** Returns the scripted result for each query. An unscripted query is a test bug and fails loudly. */
internal class StubLookup(
    vararg scripted: Pair<SolarTimesQuery, NetworkResult<Loaded<SolarTimes>>>,
) : SolarTimesLookup {
    private val results = scripted.toMap()

    override suspend fun lookUp(query: SolarTimesQuery): NetworkResult<Loaded<SolarTimes>> =
        results[query] ?: error("StubLookup has no result for $query")
}
