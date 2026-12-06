package il.soulSalttrader.shabbattimes.network.observer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeInternetAccessObserver(initialConnected: Boolean = true) : InternetAccessObserver {
    private val _hasInternetAccess = MutableSharedFlow<Boolean>(replay = 1)
    override val hasInternetAccess: Flow<Boolean> = _hasInternetAccess

    init {
        _hasInternetAccess.tryEmit(initialConnected)
    }

    suspend fun setConnected(connected: Boolean) {
        _hasInternetAccess.emit(connected)
    }
}
