package il.soulSalttrader.shabbattimes.remote.backend.api

import retrofit2.Response
import retrofit2.http.GET

/** Shared with the failure-reporting interceptor, which must not react to the probe's own failures. */
internal const val BACKEND_ALIVE_PATH = "/health/live"

interface BackendHealthApi {

    /**
     * Response<Unit> on purpose: Retrofit then returns non-2xx answers as a value instead of
     * throwing HttpException, and the (empty) body is discarded.
     *
     * The leading slash resolves against the host ROOT and ignores any path in the Retrofit base URL.
     */
    @GET(BACKEND_ALIVE_PATH)
    suspend fun alive(): Response<Unit>
}
