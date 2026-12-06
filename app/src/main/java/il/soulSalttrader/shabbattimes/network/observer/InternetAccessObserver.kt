package il.soulSalttrader.shabbattimes.network.observer

import kotlinx.coroutines.flow.Flow

interface InternetAccessObserver {
    val hasInternetAccess: Flow<Boolean>
}
