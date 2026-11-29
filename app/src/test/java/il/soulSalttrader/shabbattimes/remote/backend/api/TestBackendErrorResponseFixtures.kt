package il.soulSalttrader.shabbattimes.remote.backend.api

internal sealed interface Expected {
    data object Invalid : Expected
    data class Service(val retryable: Boolean) : Expected
}

// The app's decision for every recorded server error.
// A new server fixture fails the drift guard until it is added here.
internal val expected: Map<String, Expected> = mapOf(
    "error-installation-header-malformed" to Expected.Invalid,
    "error-installation-header-missing" to Expected.Invalid,
    "error-service-unavailable" to Expected.Service(retryable = true),

    "error-internal" to Expected.Service(retryable = true),
    "error-invalid-elevation" to Expected.Invalid,
    "error-invalid-latitude" to Expected.Invalid,
    "error-invalid-timezone" to Expected.Invalid,
    "error-invalid-timezone-fixed-offset" to Expected.Invalid,
    "error-missing-date" to Expected.Invalid,
    "error-multiple-fields" to Expected.Invalid,
    "error-remote-rejected" to Expected.Service(retryable = false),
    "error-remote-timeout" to Expected.Service(retryable = true),
    "error-remote-unavailable" to Expected.Service(retryable = true),
)
