package il.soulSalttrader.shabbattimes.remote.backend.api

import kotlinx.serialization.Serializable

@Serializable
internal data class BackendErrorResponse(
    val errorCode: String = "",
    val message: String = "",
    val traceId: String? = null,
    val retryAfterSeconds: Int? = null,
    val fieldErrors: List<BackendFieldError>? = null,
)
