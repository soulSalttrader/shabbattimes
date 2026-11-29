package il.soulSalttrader.shabbattimes.remote.backend.api

import kotlinx.serialization.Serializable

@Serializable
internal data class BackendFieldError(
    val field: String = "",
    val code: String = "",
    val message: String = "",
)
