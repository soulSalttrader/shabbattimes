package il.soulSalttrader.shabbattimes.lifecycle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Starts in the foreground by default, so every pre-existing test keeps its meaning. */
class FakeAppForegroundObserver(initiallyInForeground: Boolean = true) : AppForegroundObserver {

    private val state = MutableSharedFlow<Boolean>(replay = 1, extraBufferCapacity = 64)

    override val isInForeground: Flow<Boolean> = state

    init {
        state.tryEmit(initiallyInForeground)
    }

    fun setInForeground(value: Boolean) {
        state.tryEmit(value)
    }
}

