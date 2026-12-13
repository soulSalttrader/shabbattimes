package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import kotlinx.coroutines.CompletableDeferred

internal class RequestGate {
    private val released = CompletableDeferred<Unit>()

    var started = 0
        private set

    fun release() {
        released.complete(Unit)
    }

    fun decorate(delegate: SolarTimesRepository): SolarTimesRepository =
        object : SolarTimesRepository {
            override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> {
                started++
                released.await()
                return delegate.getSolarTimes(query)
            }
        }
}
