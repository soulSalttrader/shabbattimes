package il.soulSalttrader.shabbattimes.remote.backend.api

internal sealed interface Expected {
    data object Invalid : Expected
    data object RateLimited : Expected
    data class Service(val retryable: Boolean) : Expected
}

// The app's decision for every recorded server error.
// A new server fixture fails the drift guard until it is added here.
internal val expected: Map<String, Expected> = mapOf(
    "common/v1/error-installation-header-malformed" to Expected.Invalid,
    "common/v1/error-installation-header-missing" to Expected.Invalid,
    "common/v1/error-rate-limited" to Expected.RateLimited,
    "common/v1/error-route-not-found" to Expected.Service(retryable = false),
    "common/v1/error-service-unavailable" to Expected.Service(retryable = true),

    "autocomplete/v1/error-internal" to Expected.Service(retryable = true),
    "autocomplete/v1/error-invalid-language" to Expected.Invalid,
    "autocomplete/v1/error-missing-text" to Expected.Invalid,
    "autocomplete/v1/error-multiple-fields" to Expected.Invalid,
    "autocomplete/v1/error-remote-invalid-response" to Expected.Service(retryable = false),
    "autocomplete/v1/error-remote-rejected" to Expected.Service(retryable = false),
    "autocomplete/v1/error-remote-timeout" to Expected.Service(retryable = true),
    "autocomplete/v1/error-remote-unavailable" to Expected.Service(retryable = true),
    "autocomplete/v1/error-text-too-long" to Expected.Invalid,

    "reverse/v1/error-internal" to Expected.Service(retryable = true),
    "reverse/v1/error-invalid-language" to Expected.Invalid,
    "reverse/v1/error-invalid-longitude" to Expected.Invalid,
    "reverse/v1/error-missing-latitude" to Expected.Invalid,
    "reverse/v1/error-multiple-fields" to Expected.Invalid,
    "reverse/v1/error-remote-invalid-response" to Expected.Service(retryable = false),
    "reverse/v1/error-remote-rejected" to Expected.Service(retryable = false),
    "reverse/v1/error-remote-timeout" to Expected.Service(retryable = true),
    "reverse/v1/error-remote-unavailable" to Expected.Service(retryable = true),

    "solartimes/v1/error-internal" to Expected.Service(retryable = true),
    "solartimes/v1/error-invalid-elevation" to Expected.Invalid,
    "solartimes/v1/error-invalid-latitude" to Expected.Invalid,
    "solartimes/v1/error-invalid-timezone" to Expected.Invalid,
    "solartimes/v1/error-invalid-timezone-fixed-offset" to Expected.Invalid,
    "solartimes/v1/error-missing-date" to Expected.Invalid,
    "solartimes/v1/error-multiple-fields" to Expected.Invalid,
    "solartimes/v1/error-remote-rejected" to Expected.Service(retryable = false),
    "solartimes/v1/error-remote-timeout" to Expected.Service(retryable = true),
    "solartimes/v1/error-remote-unavailable" to Expected.Service(retryable = true),
)
