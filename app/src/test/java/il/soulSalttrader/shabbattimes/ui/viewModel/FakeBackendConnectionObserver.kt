package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionObserver
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Controllable stand-in for the real observer. replay = 1 mirrors the real one: a collector that
 * starts late still gets the latest status. Pass `initial = null` to model "first probe still running".
 */
class FakeBackendConnectionObserver(
    initial: BackendConnectionStatus? = BackendConnectionStatus.Connected,
) : BackendConnectionObserver {
    private val state = MutableSharedFlow<BackendConnectionStatus>(replay = 1, extraBufferCapacity = 64)
    override val status: Flow<BackendConnectionStatus> = state

    init {
        initial?.let(state::tryEmit)
    }

    fun setStatus(status: BackendConnectionStatus) {
        state.tryEmit(status)
    }
}
