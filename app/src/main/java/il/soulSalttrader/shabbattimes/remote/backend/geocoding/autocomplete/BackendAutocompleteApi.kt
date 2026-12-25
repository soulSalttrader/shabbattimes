package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import retrofit2.http.GET
import retrofit2.http.Query

internal interface BackendAutocompleteApi {
    @GET("/v1/geocoding/autocomplete")
    suspend fun autocomplete(
        @Query("text") text: String,
        @Query("lang") lang: String,
    ): BackendSuccessResponse<List<BackendAutocompleteResponse>>
}
