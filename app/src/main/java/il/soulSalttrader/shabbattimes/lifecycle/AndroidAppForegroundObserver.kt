package il.soulSalttrader.shabbattimes.lifecycle

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * "In the foreground" = the whole process is at least STARTED, i.e. at least one activity is visible. The process
 * lifecycle waits a moment before leaving STARTED so a configuration change does not look like going to the
 * background.
 *
 * The lifecycle is a constructor parameter so the mapping can be tested with a LifecycleRegistry; production passes
 * ProcessLifecycleOwner.get().lifecycle (see AppForegroundModule).
 *
 * Uses Lifecycle.currentStateFlow (lifecycle 2.8+), a StateFlow that may be collected from any thread. On an older
 * lifecycle, build the flow with a LifecycleEventObserver instead and put `.flowOn(Dispatchers.Main.immediate)` on it:
 * addObserver must run on the main thread.
 */
class AndroidAppForegroundObserver(lifecycle: Lifecycle) : AppForegroundObserver {
    override val isInForeground: Flow<Boolean> = lifecycle.currentStateFlow
        .map { it.isAtLeast(Lifecycle.State.STARTED) }
        .distinctUntilChanged()
}
