package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import retrofit2.http.GET
import retrofit2.http.Query

internal interface BackendReverseApi {
    @GET("/v1/geocoding/reverse")
    suspend fun reverse(
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double,
        @Query("lang") lang: String,
    ): BackendSuccessResponse<List<BackendReverseResponse>>
}
