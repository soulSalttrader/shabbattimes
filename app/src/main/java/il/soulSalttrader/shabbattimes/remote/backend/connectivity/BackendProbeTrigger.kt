package il.soulSalttrader.shabbattimes.remote.backend.connectivity

/** Producer side, all the HTTP layer needs: "a request just failed in a way that may mean the backend is down". */
internal fun interface BackendProbeTrigger {
    fun requestProbe()
}
