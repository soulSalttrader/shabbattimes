package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult

interface SolarTimesRepository {
    suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes>
}
