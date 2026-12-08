package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.remote.backend.api.BACKEND_ALIVE_PATH
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendProbeTrigger
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class BackendFailureReportingInterceptorTest : FunSpec({
    context("responses") {
        test("should pass a successful response through untouched") {
            val f = Fixture()
            val response = f.respondWith(200)

            f.interceptor.intercept(f.chain) shouldBeSameInstanceAs response

            f.trigger.requests shouldBe 0
        }

        // 500 is an application error: it says nothing about whether the backend is reachable.
        listOf(400, 401, 404, 429, 500).forEach { code ->
            test("should not report status $code") {
                val f = Fixture()
                f.respondWith(code)

                f.interceptor.intercept(f.chain)

                f.trigger.requests shouldBe 0
            }
        }

        listOf(502, 503, 504).forEach { code ->
            test("should report the gateway error $code and still return the response") {
                val f = Fixture()
                val response = f.respondWith(code)

                f.interceptor.intercept(f.chain) shouldBeSameInstanceAs response

                f.trigger.requests shouldBe 1
            }
        }
    }

    context("connection failures") {
        test("should report a failed connection and rethrow the same exception") {
            val f = Fixture()
            val failure = IOException("connection refused")
            f.failWith(failure)

            shouldThrow<IOException> { f.interceptor.intercept(f.chain) } shouldBeSameInstanceAs failure

            f.trigger.requests shouldBe 1
        }

        // OkHttp reports a cancelled call as an IOException: leaving the screen must not look like an outage.
        test("should not report a call that was cancelled on purpose") {
            val f = Fixture(cancelled = true)
            f.failWith(IOException("Canceled"))

            shouldThrow<IOException> { f.interceptor.intercept(f.chain) }

            f.trigger.requests shouldBe 0
        }
    }

    // Otherwise a failing probe would request the next probe, forever.
    context("the health endpoint") {
        test("should not report its connection failures") {
            val f = Fixture(path = BACKEND_ALIVE_PATH)
            f.failWith(IOException("connection refused"))

            shouldThrow<IOException> { f.interceptor.intercept(f.chain) }

            f.trigger.requests shouldBe 0
        }

        test("should not report its gateway errors") {
            val f = Fixture(path = BACKEND_ALIVE_PATH)
            f.respondWith(503)

            f.interceptor.intercept(f.chain)

            f.trigger.requests shouldBe 0
        }
    }
})

private class RecordingProbeTrigger : BackendProbeTrigger {
    var requests = 0
        private set

    override fun requestProbe() {
        requests++
    }
}

private class Fixture(path: String = "/solartimes", cancelled: Boolean = false) {
    val trigger = RecordingProbeTrigger()
    val interceptor = BackendFailureReportingInterceptor(trigger)

    private val httpRequest = Request.Builder().url("https://backend.test$path").build()
    private val call = mockk<Call> { every { isCanceled() } returns cancelled }
    val chain = mockk<Interceptor.Chain> {
        every { request() } returns httpRequest
        every { call() } returns call
    }

    fun respondWith(code: Int): Response =
        Response.Builder()
            .request(httpRequest)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("test")
            .build()
            .also { every { chain.proceed(httpRequest) } returns it }

    fun failWith(error: IOException) {
        every { chain.proceed(httpRequest) } throws error
    }
}
