package il.soulSalttrader.shabbattimes.common

import android.util.Log
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.ui.UiText
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeoutException

fun Throwable?.userMessage(
    connection: BackendConnectionStatus? = null
): UiText = when (this) {
    is BackendException.RateLimited     -> UiText.Resource(rateLimitRes(retryAfterSeconds))
    is BackendException.ServiceProblem,
    is BackendException.InvalidResponse -> UiText.Resource(R.string.error_server)
    is BackendException.Timeout         -> UiText.Resource(R.string.error_timeout)
    is BackendException.Network         -> UiText.Resource(networkErrorRes(connection))
    is BackendException.InvalidRequest  -> UiText.Resource(R.string.error_invalid_request)
    is BackendException.Unexpected      -> UiText.Resource(R.string.error_unknown)
    is IOException                      -> UiText.Resource(R.string.error_no_internet_connection)
    is TimeoutException                 -> UiText.Resource(R.string.error_timeout)
    is HttpException                    -> UiText.Resource(R.string.error_server)
    null                                -> UiText.Resource(R.string.error_unknown)
    else                                -> {
        if (Debug.enabled) Log.d("UnexpectedError", "Unhandled exception: ${this::class.java.simpleName}", this)
        UiText.Resource(R.string.error_unknown)
    }
}

private fun rateLimitRes(retryAfterSeconds: Int?): Pair<Int, List<Int>> =
    retryAfterSeconds?.let {
        R.string.error_rate_limited_in to listOf(it)
    } ?: (R.string.error_rate_limited to emptyList())

private fun networkErrorRes(connection: BackendConnectionStatus?): Int = when (connection) {
    NoInternet -> R.string.error_no_internet_connection

    BackendUnreachable,
    Connected,
    null       -> R.string.error_no_server_connection
}
