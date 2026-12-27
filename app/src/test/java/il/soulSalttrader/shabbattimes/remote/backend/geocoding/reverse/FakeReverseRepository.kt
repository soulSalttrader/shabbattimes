package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.repository.ReverseRepository

internal class FakeReverseRepository : ReverseRepository {
    var answer: suspend (Coordinates) -> NetworkResult<ResolvedLocation?> = {
        NetworkResult.Success(null)
    }

    override suspend fun reverse(coordinates: Coordinates) = answer(coordinates)
}
