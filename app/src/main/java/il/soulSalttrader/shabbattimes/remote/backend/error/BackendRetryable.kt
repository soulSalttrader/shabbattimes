package il.soulSalttrader.shabbattimes.remote.backend.error

internal infix fun Int.isRetryableFor(errorCode: String): Boolean =
    this in setOf(500, 503, 504) || errorCode in retryableCodes

private val retryableCodes = setOf(
    "INTERNAL_ERROR",
    "SERVICE_UNAVAILABLE",
    "REMOTE_UNAVAILABLE",
    "REMOTE_INTERNAL_ERROR",
    "REMOTE_RATE_LIMITED",
    "REMOTE_TIMEOUT",
)
