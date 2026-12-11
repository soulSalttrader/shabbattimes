package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHeaders.INSTALLATION_ID_HEADER
import il.soulSalttrader.shabbattimes.installation.domain.InstallationIdRepository
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking

internal class BackendInstallationIdInterceptor(
    private val installationId: InstallationIdRepository,
) : Interceptor {
    private val id: String by lazy {
        try {
            runBlocking { installationId.getOrCreate() }.toString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IOException("installation id unavailable", e)
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().newBuilder().header(INSTALLATION_ID_HEADER, id).build())
}
