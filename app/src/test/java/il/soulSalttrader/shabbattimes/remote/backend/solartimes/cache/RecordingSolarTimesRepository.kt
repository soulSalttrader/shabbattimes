package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository

/** Records every query and returns the scripted results in order, then a success built from the query. */
internal class RecordingSolarTimesRepository(
    vararg scripted: NetworkResult<SolarTimes>,
) : SolarTimesRepository {
    private val queue = ArrayDeque(scripted.toList())

    val queries = mutableListOf<SolarTimesQuery>()
    val callCount: Int get() = queries.size

    override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> {
        queries += query
        return queue.removeFirstOrNull() ?: NetworkResult.Success(buildSolarTimes(date = query.date))
    }
}
