package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult

fun interface ReverseRepository {
    /**
     * Success with null means there is no place near the coordinates.
     * It is not an error.
     * */
    suspend fun reverse(coordinates: Coordinates): NetworkResult<ResolvedLocation?>
}
