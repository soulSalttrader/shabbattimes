package il.soulSalttrader.shabbattimes.remote.backend.error

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendFieldError

internal sealed class BackendException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /**
     * 400.
     * The app sent something the server rejects, so this is a bug here, not a user-facing state.
     * */
    class InvalidRequest(
        val fieldErrors: List<BackendFieldError>,
        val traceId: String?,
    ) : BackendException("invalid request: ${fieldErrors.joinToString { "${it.field}:${it.code}" }}")

    /**
     * 429.
     * Wait [retryAfterSeconds], if known.
     * */
    class RateLimited(val retryAfterSeconds: Int?) : BackendException("rate limited")

    /**
     * Server or provider problem.
     * [retryable] follows the error code table in the API docs.
     * */
    class ServiceProblem(
        val httpStatus: Int,
        val errorCode: String,
        val retryable: Boolean,
        val traceId: String?,
    ) : BackendException("service problem $httpStatus $errorCode")

    class Timeout(cause: Throwable) : BackendException("timeout", cause)
    class Network(cause: Throwable) : BackendException("network error", cause)
    class Unexpected(cause: Throwable) : BackendException("unexpected", cause)
    class InvalidResponse(cause: Throwable) : BackendException("invalid response", cause)
}
