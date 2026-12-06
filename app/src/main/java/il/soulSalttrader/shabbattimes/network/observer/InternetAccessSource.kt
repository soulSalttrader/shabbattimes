package il.soulSalttrader.shabbattimes.network.observer

import kotlinx.coroutines.flow.Flow

interface InternetAccessSource {
    fun observe(): Flow<Boolean>
}
