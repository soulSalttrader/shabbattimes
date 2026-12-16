package il.soulSalttrader.shabbattimes.remote.backend.api

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

internal data class BackendApiConfig(val baseUrl: HttpUrl) {
    companion object {
        fun from(
            raw: String,
            allowCleartext: Boolean,
        ): BackendApiConfig {
            require(raw.isNotBlank()) { "Backend base URL is not configured (backend.base.url / backend.base.url.release)" }
            val url = (if (raw.endsWith("/")) raw else "$raw/").toHttpUrl()
            require(allowCleartext || url.isHttps) { "Release builds must use an https backend URL" }

            return BackendApiConfig(url)
        }

        const val CONNECTION_TIMEOUT_SECONDS = 10L
        const val READ_TIMEOUT_SECONDS = 25L
        const val CALL_TIMEOUT_SECONDS = 30L
    }
}
