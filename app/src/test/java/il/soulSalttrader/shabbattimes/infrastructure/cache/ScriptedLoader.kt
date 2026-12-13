package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.network.NetworkResult

/** Returns the scripted results in order and counts calls. */
internal class ScriptedLoader<V : Any>(vararg results: NetworkResult<V>) {
    private val queue = ArrayDeque(results.toList())

    var callCount = 0
        private set

    val load: suspend () -> NetworkResult<V> = {
        callCount++
        queue.removeFirstOrNull() ?: error("ScriptedLoader has no result left for call $callCount")
    }
}
