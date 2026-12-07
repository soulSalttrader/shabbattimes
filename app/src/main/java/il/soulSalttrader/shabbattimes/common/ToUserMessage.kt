package il.soulSalttrader.shabbattimes.common

import android.util.Log
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.ui.UiText
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeoutException

fun Throwable?.userMessage(
    isOnline: Boolean = true
): UiText = when (this) {
    is BackendException.RateLimited    -> retryAfterSeconds
        ?.let { UiText.Resource(R.string.error_rate_limited_in, listOf(it)) }
        ?: UiText.Resource(R.string.error_rate_limited)

    is BackendException.ServiceProblem,
    is BackendException.InvalidResponse -> UiText.Resource(R.string.error_server)

    is BackendException.Timeout         -> UiText.Resource(R.string.error_timeout)
    is BackendException.Network         -> UiText.Resource(
        if (isOnline) R.string.error_no_server_connection else R.string.error_no_internet_connection,
    )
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
