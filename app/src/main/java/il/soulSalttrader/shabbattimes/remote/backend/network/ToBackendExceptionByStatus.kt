package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendErrorResponse
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.error.isRetryableFor
import retrofit2.HttpException
import kotlinx.serialization.json.Json

internal fun HttpException.toBackendExceptionByStatus(json: Json): BackendException {
    val status = code()
    val body = response()?.errorBody()?.string()
    val error = body?.let { runCatching { json.decodeFromString<BackendErrorResponse>(it) }.getOrNull() }
    val retryAfter = error?.retryAfterSeconds ?: response()?.headers()?.get("Retry-After")?.toIntOrNull()
    val code = error?.errorCode ?: "UNKNOWN" // e.g. an HTML 502 from a proxy

    return when (status) {
        429  -> BackendException.RateLimited(retryAfter)
        400  -> BackendException.InvalidRequest(error?.fieldErrors.orEmpty(), error?.traceId)
        else -> BackendException.ServiceProblem(
            httpStatus = status,
            errorCode = code,
            retryable = status isRetryableFor code,
            traceId = error?.traceId,
        )
    }
}
