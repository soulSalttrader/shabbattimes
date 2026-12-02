package il.soulSalttrader.shabbattimes.common

import android.util.Log
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.model.SolarTimesException
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.ui.UiText
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeoutException

fun Throwable?.userMessage(): UiText = when (this) {
    is SolarTimesException.InvalidRequest -> UiText.Resource(R.string.error_invalid_request)
    is SolarTimesException.InvalidDate    -> UiText.Resource(R.string.error_invalid_date)
    is IOException                        -> UiText.Resource(R.string.error_no_internet)
    is TimeoutException                   -> UiText.Resource(R.string.error_timeout)
    is SolarTimesException.InvalidTimezone,
    is SolarTimesException.UnknownError,
    is HttpException                      -> UiText.Resource(R.string.error_server)
    null                                  -> UiText.Resource(R.string.error_unknown)
    else -> {
        if (Debug.enabled) Log.d("UnexpectedError", "Unhandled exception: ${this::class.java.simpleName}", this)
        UiText.Resource(R.string.error_unknown)
    }
}

fun Throwable.asNetworkFailure(): NetworkResult.Failure = NetworkResult.Failure(cause = this)
