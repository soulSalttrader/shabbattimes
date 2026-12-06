package il.soulSalttrader.shabbattimes.network.observer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onStart

internal class FakeInternetAccessSource : InternetAccessSource {
    private val values = MutableSharedFlow<Boolean>(replay = 1, extraBufferCapacity = 64)

    /** How many times the observer started collecting this source (a restart increments it). */
    var collections = 0
        private set

    /** How many collectors are subscribed to this source right now. */
    val activeCollectors: Int get() = values.subscriptionCount.value

    override fun observe(): Flow<Boolean> = values.onStart { collections++ }

    fun emit(value: Boolean) {
        values.tryEmit(value)
    }
}
