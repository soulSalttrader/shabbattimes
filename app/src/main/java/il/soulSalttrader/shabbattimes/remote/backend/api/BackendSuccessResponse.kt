package il.soulSalttrader.shabbattimes.remote.backend.api

import kotlinx.serialization.Serializable

@Serializable
internal data class BackendSuccessResponse<T>(
    val code: String = "",
    val message: String = "",
    val data: T,
)
