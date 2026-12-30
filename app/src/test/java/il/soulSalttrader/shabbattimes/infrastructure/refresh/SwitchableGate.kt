package il.soulSalttrader.shabbattimes.infrastructure.refresh

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import kotlinx.coroutines.CompletableDeferred

/**
 * Like RequestGate, but it can be closed again:
 * open for the first load, closed for the load under test.
 * */
internal class SwitchableGate {
    private var gate = CompletableDeferred<Unit>().apply { complete(Unit) } // open

    var started = 0
        private set

    fun close() {
        if (gate.isCompleted) gate = CompletableDeferred()
    }

    fun open() {
        gate.complete(Unit)
    }

    fun decorate(
        delegate: SolarTimesRepository,
    ): SolarTimesRepository = object : SolarTimesRepository {
            override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> {
                started++
                val current = gate
                current.await()
                return delegate.getSolarTimes(query)
            }
        }
}
