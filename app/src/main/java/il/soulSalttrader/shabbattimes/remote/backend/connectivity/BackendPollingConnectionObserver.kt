package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.di.ApplicationScope
import il.soulSalttrader.shabbattimes.lifecycle.AppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessObserver
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Layers "can we reach our server?" on top of "does the device have internet access?"
 *
 * - No internet: [BackendConnectionStatus.NoInternet]; the server is not probed.
 * - Internet, probe fails: [BackendConnectionStatus.BackendUnreachable]; probe frequently.
 * - Internet, probe succeeds: [BackendConnectionStatus.Connected]; probe less frequently.
 *
 * Probing runs only while [status] has active collectors, plus a short grace period.
 */
@Singleton
internal class BackendPollingConnectionObserver @Inject constructor(
    networkObserver: InternetAccessObserver,
    private val backendReachability: BackendReachabilityChecker,
    private val probeRequests: BackendProbeRequests,
    private val appForeground: AppForegroundObserver,
    @ApplicationScope scope: CoroutineScope,
) : BackendConnectionObserver {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val status: Flow<BackendConnectionStatus> = networkObserver.hasInternetAccess
        // flatMapLatest restarts the polling loop on every upstream value, so equal values must not pass.
        .distinctUntilChanged()
        .flatMapLatest { hasInternet ->
            if (hasInternet) pollBackendStatus() else flowOf(BackendConnectionStatus.NoInternet)
        }
        .distinctUntilChanged()
        .shareIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = STOP_TIMEOUT_MS,
                // Do not replay a status that may be minutes old to a new collector...
                replayExpirationMillis = 0,
            ),
            // ...but DO replay the latest one while sharing is active: the status only emits on change.
            replay = 1,
        )

    // The probing loop only exists while the app is visible.
    // Leaving the foreground cancels it (flatMapLatest), returning starts a fresh one, which probes immediately.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun pollBackendStatus(): Flow<BackendConnectionStatus> = appForeground.isInForeground
        .distinctUntilChanged()
        .flatMapLatest { inForeground -> if (inForeground) probeLoop() else emptyFlow() }

    private fun probeLoop(): Flow<BackendConnectionStatus> = flow {
        // A report made while nobody was probing (NoInternet, or the app in the background) is old news.
        probeRequests.discardPending()

        while (true) {
            val reachable = backendReachability.isReachable()
            emit(if (reachable) BackendConnectionStatus.Connected else BackendConnectionStatus.BackendUnreachable)

            val interval = if (reachable) HEALTHY_POLL_INTERVAL else UNREACHABLE_POLL_INTERVAL
            delay(MIN_PROBE_GAP)
            withTimeoutOrNull(interval - MIN_PROBE_GAP) { probeRequests.awaitRequest() }
        }
    }

    internal companion object {
        val HEALTHY_POLL_INTERVAL = 30.seconds
        val UNREACHABLE_POLL_INTERVAL = 5.seconds

        // Must stay below both intervals.
        // A trailing probe after a burst of reports is at most this far away.
        val MIN_PROBE_GAP = 2.seconds
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
