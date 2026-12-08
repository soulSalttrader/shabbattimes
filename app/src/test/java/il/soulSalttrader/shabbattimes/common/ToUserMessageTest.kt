package il.soulSalttrader.shabbattimes.common

import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.ui.UiText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException

class ToUserMessageTest : FunSpec({
    data class Case(val name: String, val error: Throwable?, val expected: Int, val status: BackendConnectionStatus = Connected)

    fun httpException() = HttpException(
        Response.error<Unit>(500, "".toResponseBody("application/json".toMediaType()))
    )

    val cases = listOf(
        Case("RateLimited with seconds", BackendException.RateLimited(30), R.string.error_rate_limited_in),
        Case("RateLimited without seconds", BackendException.RateLimited(null), R.string.error_rate_limited),
        Case("retryable ServiceProblem", BackendException.ServiceProblem(503, "SERVICE_UNAVAILABLE", true, null), R.string.error_server),
        Case("non-retryable ServiceProblem", BackendException.ServiceProblem(502, "REMOTE_REJECTED", false, null), R.string.error_server),
        Case("InvalidResponse", BackendException.InvalidResponse(IllegalStateException()), R.string.error_server),
        Case("Timeout", BackendException.Timeout(SocketTimeoutException()), R.string.error_timeout),
        Case("Network", BackendException.Network(UnknownHostException()), R.string.error_no_server_connection),
        Case("Network", BackendException.Network(UnknownHostException()), R.string.error_no_internet_connection, NoInternet),
        Case("InvalidRequest", BackendException.InvalidRequest(emptyList(), null), R.string.error_invalid_request),
        Case("Unexpected", BackendException.Unexpected(IllegalStateException()), R.string.error_unknown),

        // legacy branches, until the geocoding slices are rewired
        Case("IOException", IOException(), R.string.error_no_internet_connection),
        Case("java TimeoutException", TimeoutException(), R.string.error_timeout),
        Case("HttpException", httpException(), R.string.error_server),
        Case("null", null, R.string.error_unknown),
        Case("unknown exception", IllegalStateException("boom"), R.string.error_unknown),

        // the cause is not searched, so a wrapper is not unwrapped
        Case("wrapped IOException", RuntimeException(IOException()), R.string.error_unknown),

        // the backend type wins over its cause
        Case("Timeout with IOException cause", BackendException.Timeout(IOException()), R.string.error_timeout),
        Case("Network with IOException cause", BackendException.Network(IOException()), R.string.error_no_server_connection),
        Case("Network with IOException cause", BackendException.Network(IOException()), R.string.error_no_internet_connection, NoInternet),
    )

    cases.forEach { case ->
        test("should map ${case.name} to the right message with established internet connection") {
            case.error.userMessage(case.status).shouldBeInstanceOf<UiText.Resource>().id shouldBe case.expected
        }
    }
})
