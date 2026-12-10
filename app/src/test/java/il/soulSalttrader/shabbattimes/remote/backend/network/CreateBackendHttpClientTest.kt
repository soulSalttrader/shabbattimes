package il.soulSalttrader.shabbattimes.remote.backend.network

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import okhttp3.Interceptor

class CreateBackendHttpClientTest : FunSpec({
    lateinit var backendProbeTrigger: Interceptor
    beforeTest { backendProbeTrigger = mockk<BackendFailureReportingInterceptor>() }

    test("should give the backend client timeouts longer than the server's provider worst case") {
        val client = createBackendHttpClient(isDebug = false, installationId = { it.proceed(it.request()) }, backendProbeTrigger)
        client.connectTimeoutMillis shouldBe 10_000
        client.readTimeoutMillis shouldBe 25_000
        client.callTimeoutMillis shouldBe 30_000
    }
})
