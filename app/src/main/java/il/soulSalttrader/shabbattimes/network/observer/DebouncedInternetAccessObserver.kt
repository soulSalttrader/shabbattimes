package il.soulSalttrader.shabbattimes.network.observer

import il.soulSalttrader.shabbattimes.di.ApplicationScope
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn

@Singleton
class DebouncedInternetAccessObserver @Inject constructor(
    source: InternetAccessSource,
    @param:ApplicationScope private val scope: CoroutineScope,
) : InternetAccessObserver {

    @OptIn(FlowPreview::class)
    override val hasInternetAccess: Flow<Boolean> = source
        .observe()
        .debounce(DEBOUNCE_MS.milliseconds)
        // Must come AFTER debounce: a dip that settles back to the previous value
        // (true -> false -> true inside the window) would otherwise publish `true` twice.
        .distinctUntilChanged()
        .shareIn(
            scope = scope,
            started = WhileSubscribed(
                stopTimeoutMillis = STOP_TIMEOUT_MS,
                replayExpirationMillis = 0,
            ),
            replay = 1,
        )

    internal companion object {
        const val DEBOUNCE_MS = 300L
        internal const val STOP_TIMEOUT_MS = 5_000L
    }
}
