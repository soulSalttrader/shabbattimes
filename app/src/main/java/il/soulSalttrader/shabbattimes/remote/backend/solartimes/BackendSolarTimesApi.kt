package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import retrofit2.http.GET
import retrofit2.http.Query

internal interface BackendSolarTimesApi {
    @GET("/v1/astronomy/solartimes")
    suspend fun getSolarTimes(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("date") date: String,         // ISO yyyy-MM-dd
        @Query("timezone") timezone: String, // tz database id, always sent
    ): BackendSuccessResponse<BackendSolarTimesResponse>
}
