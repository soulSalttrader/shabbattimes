package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.di.ApplicationScope
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/**
 * Layers "can we reach OUR server" on top of "does the device have internet":
 *
 *  - no internet            -> [BackendConnectionStatus.NoInternet], the server is not probed at all
 *  - internet, probe fails  -> [BackendConnectionStatus.BackendUnreachable], re-probed quickly
 *  - internet, probe passes -> [BackendConnectionStatus.Connected], re-probed slowly
 *
 * Probing only runs while someone collects [status] (plus a short grace period).
 */
@Singleton
internal class BackendPollingConnectionObserver @Inject constructor(
    networkObserver: InternetAccessObserver,
    private val backendReachability: BackendReachabilityChecker,
    @param:ApplicationScope scope: CoroutineScope,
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
                // Do not replay a status that may be minutes old to a new collector.
                replayExpirationMillis = 0,
            ),
            replay = 1,
        )

    private fun pollBackendStatus(): Flow<BackendConnectionStatus> = flow {
        while (true) {
            val reachable = backendReachability.isReachable()
            emit(if (reachable) BackendConnectionStatus.Connected else BackendConnectionStatus.BackendUnreachable)
            delay(if (reachable) HEALTHY_POLL_INTERVAL else UNREACHABLE_POLL_INTERVAL)
        }
    }

    internal companion object {
        val HEALTHY_POLL_INTERVAL = 30.seconds
        val UNREACHABLE_POLL_INTERVAL = 5.seconds
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
