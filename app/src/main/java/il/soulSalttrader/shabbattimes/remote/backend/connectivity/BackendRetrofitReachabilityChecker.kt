package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHealthApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * Probes the backend through the same Retrofit/OkHttp stack the real calls use, so the answer
 * reflects the path the app actually takes (DNS, TLS, proxy, interceptors).
 *
 * Any failure (connection refused, DNS, TLS, timeout, non-2xx) means "unreachable".
 * Exception is caught broadly on purpose: the probe must never crash its caller, and different
 * failure modes surface as different exception types. Cancellation is always rethrown so
 * structured concurrency keeps working.
 *
 * Retrofit's suspend calls cancel the underlying OkHttp call when the coroutine is cancelled, so
 * the timeout below also aborts the request, not just the waiting.
 */
internal class BackendRetrofitReachabilityChecker @Inject constructor(
    private val api: BackendHealthApi,
) : BackendReachabilityChecker {

    override suspend fun isReachable(): Boolean = try {
        withTimeoutOrNull(TIMEOUT) { api.alive().isSuccessful } ?: false
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    internal companion object {
        val TIMEOUT = 3.seconds
    }
}
