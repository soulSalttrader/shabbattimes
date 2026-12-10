package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.remote.backend.api.BACKEND_ALIVE_PATH
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendProbeTrigger
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException

/**
 * Turns "a request to the backend just failed" into "check the connection now", so the status does not lag
 * a whole poll interval behind what the user just experienced.
 *
 * It only REQUESTS a probe. The probe stays the single source of truth, so a false alarm costs one cheap request.
 *
 *  - IOException (refused, reset, DNS, TLS, timeout): reported, unless the call was cancelled on purpose
 *    (the user left the screen): OkHttp reports a cancellation as an IOException too.
 *  - 502 / 503 / 504: reported. This is what a reverse proxy answers while the backend behind it is down.
 *  - Any other status, including 500: not reported. An application error says nothing about reachability.
 *  - The health endpoint itself: never reported, otherwise a failing probe would trigger the next probe.
 */
internal class BackendFailureReportingInterceptor(
    private val probeTrigger: BackendProbeTrigger,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.endsWith(BACKEND_ALIVE_PATH)) return chain.proceed(request)

        val response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            // A call timeout makes OkHttp cancel the call itself, so isCanceled() alone cannot tell it from the user leaving.
            val cancelledOnPurpose = chain.call().isCanceled() && e !is InterruptedIOException
            if (!cancelledOnPurpose) probeTrigger.requestProbe()
            throw e
        }

        if (response.code in GATEWAY_ERRORS) probeTrigger.requestProbe()
        return response
    }

    private companion object {
        val GATEWAY_ERRORS = setOf(502, 503, 504)
    }
}
