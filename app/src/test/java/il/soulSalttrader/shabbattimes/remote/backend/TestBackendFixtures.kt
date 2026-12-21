package il.soulSalttrader.shabbattimes.remote.backend

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import kotlinx.serialization.json.JsonObject

internal interface ProbeApi {
    @GET("probe")
    suspend fun probe(): BackendSuccessResponse<JsonObject>
}

internal fun probeApi(server: MockWebServer, client: OkHttpClient = OkHttpClient()): ProbeApi =
    Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(client)
        .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ProbeApi::class.java)

internal fun testRetrofit(server: MockWebServer, client: OkHttpClient = OkHttpClient()): Retrofit =
    Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(client)
        .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
        .build()
