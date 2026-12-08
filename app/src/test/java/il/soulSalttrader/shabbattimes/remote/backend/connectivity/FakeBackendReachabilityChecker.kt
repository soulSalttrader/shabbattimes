package il.soulSalttrader.shabbattimes.remote.backend.connectivity

/** Controllable server health probe that counts how often it was asked. */
internal class FakeBackendReachabilityChecker(var reachable: Boolean = true) : BackendReachabilityChecker {
    var calls = 0
        private set

    override suspend fun isReachable(): Boolean {
        calls++
        return reachable
    }
}
