package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.lifecycle.FakeAppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessObserver
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHealthApi
import il.soulSalttrader.shabbattimes.remote.backend.network.BackendFailureReportingInterceptor
import il.soulSalttrader.shabbattimes.remote.backend.network.createBackendHttpClient
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class BackendProbeOnFailureEndToEndSpec : FunSpec({
    test("should report BackendUnreachable within seconds of a failed request, not at the next scheduled probe") {
        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = MockResponse()
            }
            start()
        }
        val probeRequests = BackendProbeRequests()
        val client = createBackendHttpClient(
            isDebug = false,
            installationId = { chain -> chain.proceed(chain.request()) },
            failureReporting = BackendFailureReportingInterceptor(probeRequests),
        )
        val retrofit = Retrofit.Builder().baseUrl(server.url("/")).client(client).build()
        val ping = retrofit.create(PingApi::class.java)

        val appForeground = FakeAppForegroundObserver()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val observer = BackendPollingConnectionObserver(
            networkObserver = FakeInternetAccessObserver(initialConnected = true),
            backendReachability = BackendRetrofitReachabilityChecker(retrofit.create(BackendHealthApi::class.java)),
            probeRequests = probeRequests,
            appForeground = appForeground,
            scope = scope,
        )
        val statuses = Channel<BackendConnectionStatus>(Channel.UNLIMITED)
        scope.launch { observer.status.collect { statuses.send(it) } }

        try {
            withTimeout(5.seconds) { statuses.receive() } shouldBe BackendConnectionStatus.Connected

            server.close()
            shouldThrow<IOException> { ping.ping() } // a real request fails against the stopped server

            // Without the feature the next probe is about 30 s away and this times out.
            withTimeout(6.seconds) { statuses.receive() } shouldBe BackendConnectionStatus.BackendUnreachable
        } finally {
            scope.cancel()
        }
    }
})

private interface PingApi {
    @GET("/ping")
    suspend fun ping(): Response<Unit>
}
