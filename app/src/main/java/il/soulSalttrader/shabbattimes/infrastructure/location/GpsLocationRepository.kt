package il.soulSalttrader.shabbattimes.infrastructure.location

import android.location.Location
import kotlinx.coroutines.flow.Flow

interface GpsLocationRepository {
    val location: Flow<Location?>
    suspend fun fetchLastKnownLocation()
}
