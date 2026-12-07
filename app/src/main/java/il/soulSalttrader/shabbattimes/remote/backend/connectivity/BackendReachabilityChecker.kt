package il.soulSalttrader.shabbattimes.remote.backend.connectivity

/** One-shot probe: can we reach our own server right now? */
internal fun interface BackendReachabilityChecker {
    suspend fun isReachable(): Boolean
}
