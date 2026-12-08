package il.soulSalttrader.shabbattimes.remote.backend.api

import retrofit2.Response
import retrofit2.http.GET

interface BackendHealthApi {

    /**
     * Response<Unit> on purpose: Retrofit then returns non-2xx answers as a value instead of
     * throwing HttpException, and the (empty) body is discarded.
     *
     * The leading slash resolves against the host ROOT and ignores any path in the Retrofit base URL.
     * Keep it if `/health/live` is mounted at the root of the Ktor app; drop it if the route lives
     * under the same prefix as the rest of the API (e.g. base URL `https://host/api/`).
     */
    @GET("/health/live")
    suspend fun alive(): Response<Unit>
}
