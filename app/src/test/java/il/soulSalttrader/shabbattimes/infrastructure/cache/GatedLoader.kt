package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.network.NetworkResult
import kotlinx.coroutines.CompletableDeferred

/** Suspends every call until [release], so a test can act while a load is in flight. */
internal class GatedLoader<V : Any>(private val result: NetworkResult<V>) {
    private val gate = CompletableDeferred<Unit>()

    var started = 0
        private set

    val load: suspend () -> NetworkResult<V> = {
        started++
        gate.await()
        result
    }

    fun release() {
        gate.complete(Unit)
    }
}
