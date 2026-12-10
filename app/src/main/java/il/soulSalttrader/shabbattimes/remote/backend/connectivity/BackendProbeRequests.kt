package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import kotlinx.coroutines.channels.Channel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Carries probe requests from the HTTP layer to the polling loop.
 *
 * Uses a conflated channel intentionally: multiple requests made before the polling loop
 * processes them collapse into a single pending request. Requests made while the loop
 * is not waiting are retained for its next iteration.
 *
 * Kept separate from the observer to avoid a dependency cycle in the Dagger graph:
 * observer -> reachability checker -> health API -> Retrofit -> OkHttp -> interceptor -> trigger.
 *
 * The interceptor depends only on this class. The observer also depends on it,
 * but this class has no dependency on either.
 */
@Singleton
internal class BackendProbeRequests @Inject constructor() : BackendProbeTrigger {
    private val requests = Channel<Unit>(Channel.CONFLATED)

    override fun requestProbe() {
        requests.trySend(Unit) // never fails: a conflated channel always accepts
    }

    /** Suspends until a probe is requested; returns at once if one is already pending. */
    suspend fun awaitRequest() {
        requests.receive()
    }

    /** Forgets a pending request: used when a loop starts, because it probes right away anyway. */
    fun discardPending() {
        requests.tryReceive()
    }
}
