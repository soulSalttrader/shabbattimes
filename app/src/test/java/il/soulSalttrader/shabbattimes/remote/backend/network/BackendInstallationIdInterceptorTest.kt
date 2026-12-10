package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.network.OkHttpClientFactory
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHeaders.INSTALLATION_ID_HEADER
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.probeApi
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class BackendInstallationIdInterceptorTest : FunSpec({
    lateinit var server: MockWebServer
    lateinit var backendProbeTrigger: BackendFailureReportingInterceptor

    beforeTest {
        server = MockWebServer().apply { start() }
        backendProbeTrigger = mockk<BackendFailureReportingInterceptor>()

        every { backendProbeTrigger.intercept(any()) } answers {
            val chain = firstArg<Interceptor.Chain>()
            chain.proceed(chain.request())
        }
    }

    afterTest { server.close() }

    fun enqueueOk(times: Int = 1) = repeat(times) { server.enqueue(MockResponse.Builder().code(200).build()) }
    fun OkHttpClient.call() =
        newCall(Request.Builder().url(server.url("/probe")).build()).execute().use { }

    test("should send the installation id on every request") {
        val repo = FakeBackendInstallationIdRepository()
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)
        enqueueOk(3)

        repeat(3) { client.call() }

        repeat(3) { server.takeRequest().headers[INSTALLATION_ID_HEADER] shouldBe repo.id.toString() }
    }

    test("should read the repository only once across requests") {
        val repo = FakeBackendInstallationIdRepository()
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)
        enqueueOk(3)

        repeat(3) { client.call() }

        repo.calls shouldBe 1
    }

    test("should replace an installation id header that the caller already set") {
        val repo = FakeBackendInstallationIdRepository()
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)
        enqueueOk()

        client.newCall(
            Request.Builder().url(server.url("/probe")).header(INSTALLATION_ID_HEADER, "spoofed").build()
        ).execute().use { }

        server.takeRequest().headers.values(INSTALLATION_ID_HEADER) shouldBe listOf(repo.id.toString())
    }

    test("should not send the installation id from the third-party client") {
        val client = OkHttpClientFactory.create(isDebug = false)
        enqueueOk()

        client.call()

        server.takeRequest().headers[INSTALLATION_ID_HEADER] shouldBe null
    }

    test("should fail the call with IOException, not crash, when the id is unavailable") {
        val repo = FakeBackendInstallationIdRepository(failures = 1)
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)

        shouldThrow<IOException> { client.call() }

        server.requestCount shouldBe 0 // nothing reached the network
    }

    test("should retry reading the id on the next request after a failure") {
        val repo = FakeBackendInstallationIdRepository(failures = 1)
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)
        enqueueOk()

        shouldThrow<IOException> { client.call() }
        client.call()

        server.takeRequest().headers[INSTALLATION_ID_HEADER] shouldBe repo.id.toString()
        repo.calls shouldBe 2
    }

    test("should map an unavailable id to BackendException.Network") {
        val repo = FakeBackendInstallationIdRepository(failures = 1)
        val client = createBackendHttpClient(isDebug = false, BackendInstallationIdInterceptor(repo), backendProbeTrigger)
        val api = probeApi(server, client)

        shouldThrow<BackendException.Network> { backendCall { api.probe() } }
    }

    test("should redact the installation id in debug logs") {
        val repo = FakeBackendInstallationIdRepository()
        val logs = mutableListOf<String>()
        val client = createBackendHttpClient(
            isDebug = true,
            installationId = BackendInstallationIdInterceptor(repo),
            failureReporting = backendProbeTrigger,
            logger = { logs += it },
        )
        enqueueOk()

        client.call()

        logs.any { it.startsWith(INSTALLATION_ID_HEADER) } shouldBe true // header is logged
        logs.none { repo.id.toString() in it } shouldBe true             // but its value is not
    }
})
