package il.soulSalttrader.shabbattimes.network.observer

import android.net.ConnectivityManager
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow

class ConnectivityManagerInternetAccessSource @Inject constructor(
    private val connectivityManager: ConnectivityManager,
) : InternetAccessSource {
    override fun observe(): Flow<Boolean> = connectivityManager.internetAccessFlow()
}
