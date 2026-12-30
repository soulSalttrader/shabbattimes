package il.soulSalttrader.shabbattimes.remote.backend.solartimes.error

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository

/** Fails the queries that match [failWhen] and records every query that reaches it. */
internal class SelectiveFailures {
    var failWhen: (SolarTimesQuery) -> Boolean = { false }
    val queries = mutableListOf<SolarTimesQuery>()

    fun decorate(delegate: SolarTimesRepository): SolarTimesRepository =
        object : SolarTimesRepository {
            override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> {
                queries += query
                return if (failWhen(query)) {
                    NetworkResult.Failure(IllegalStateException("offline"))
                } else {
                    delegate.getSolarTimes(query)
                }
            }
        }
}
