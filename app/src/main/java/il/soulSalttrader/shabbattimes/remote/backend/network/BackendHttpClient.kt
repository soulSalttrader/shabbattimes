package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.CALL_TIMEOUT_SECONDS
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.CONNECTION_TIMEOUT_SECONDS
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.READ_TIMEOUT_SECONDS
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHeaders.INSTALLATION_ID_HEADER
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.logging.HttpLoggingInterceptor.Level
import okhttp3.logging.HttpLoggingInterceptor.Logger
import java.util.concurrent.TimeUnit.SECONDS

internal fun createBackendHttpClient(
    isDebug: Boolean,
    installationId: Interceptor,
    failureReporting: Interceptor,
    logger: Logger = Logger.DEFAULT,
): OkHttpClient = OkHttpClient.Builder().apply {
    connectTimeout(CONNECTION_TIMEOUT_SECONDS, SECONDS)
    readTimeout(READ_TIMEOUT_SECONDS, SECONDS)
    callTimeout(CALL_TIMEOUT_SECONDS, SECONDS)
    addInterceptor(installationId)
    addInterceptor(failureReporting)

    if (isDebug) {
        addInterceptor(
            HttpLoggingInterceptor(logger).apply {
                level = Level.BODY
                redactHeader(INSTALLATION_ID_HEADER)
            },
        )
    }

}.build()
