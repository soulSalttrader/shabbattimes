package il.soulSalttrader.shabbattimes.remote.backend.api

import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.network.backendCall
import il.soulSalttrader.shabbattimes.remote.backend.probeApi
import il.soulSalttrader.shabbattimes.remote.backend.support.ContractFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class BackendErrorResponseTest : FunSpec({
    lateinit var server: MockWebServer
    beforeTest { server = MockWebServer().apply { start() } }
    afterTest { server.close() }

    suspend fun failureFor(
        status: Int,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): BackendException {
        server.enqueue(
            MockResponse.Builder().code(status).body(body).apply {
                addHeader("Content-Type", "application/json")
                headers.forEach { (key, value) -> addHeader(key, value) }
            }.build()
        )

        return shouldThrow<BackendException> { backendCall { probeApi(server).probe() } }
    }

    context("recorded server errors") {
        val fixtures = ContractFixtures.errors()

        test("should have an expectation for every error fixture and no stale ones") {
            fixtures.map { it.id } shouldContainExactlyInAnyOrder expected.keys
        }

        fixtures.forEach { fixture ->
            val exp = expected[fixture.id] ?: return@forEach
            test("should map ${fixture.id} to $exp") {
                val error = failureFor(fixture.status, fixture.body.toString())
                val errorCode = fixture.body.getValue("errorCode").jsonPrimitive.content

                when (exp) {
                    is Expected.Invalid -> {
                        val invalid = error.shouldBeInstanceOf<BackendException.InvalidRequest>()
                        invalid.fieldErrors.size shouldBe ((fixture.body["fieldErrors"] as? JsonArray)?.size ?: 0)
                        invalid.traceId shouldBe fixture.body["traceId"]?.jsonPrimitive?.contentOrNull
                    }
                    is Expected.Service -> {
                        val service = error.shouldBeInstanceOf<BackendException.ServiceProblem>()
                        service.httpStatus shouldBe fixture.status
                        service.errorCode shouldBe errorCode
                        service.retryable shouldBe exp.retryable
                    }
                    is Expected.RateLimited -> error.shouldBeInstanceOf<BackendException.RateLimited>()
                        .retryAfterSeconds shouldBe fixture.body["retryAfterSeconds"]?.jsonPrimitive?.intOrNull
                }
            }
        }
    }

    context("synthetic responses") {
        test("should map 429 with Retry-After header and no body to RateLimited") {
            val error = failureFor(429, "", mapOf("Retry-After" to "30"))
            error.shouldBeInstanceOf<BackendException.RateLimited>().retryAfterSeconds shouldBe 30
        }

        test("should prefer retryAfterSeconds from the body over the header") {
            val body = """{"errorCode":"RATE_LIMITED","message":"x","retryAfterSeconds":12}"""
            val error = failureFor(429, body, mapOf("Retry-After" to "30"))
            error.shouldBeInstanceOf<BackendException.RateLimited>().retryAfterSeconds shouldBe 12
        }

        test("should map 429 without any retry hint to RateLimited with null seconds") {
            failureFor(429, "").shouldBeInstanceOf<BackendException.RateLimited>().retryAfterSeconds shouldBe null
        }

        test("should map a non-JSON 502 to a non-retryable ServiceProblem with code UNKNOWN") {
            val error = failureFor(502, "<html>Bad Gateway</html>")
                .shouldBeInstanceOf<BackendException.ServiceProblem>()
            error.errorCode shouldBe "UNKNOWN"
            error.retryable shouldBe false
            error.httpStatus shouldBe 502
        }

        test("should parse an unknown future errorCode and ignore unknown keys") {
            val body = """{"errorCode":"SOMETHING_NEW","message":"m","newField":1,"traceId":null}"""
            val error = failureFor(500, body).shouldBeInstanceOf<BackendException.ServiceProblem>()
            error.errorCode shouldBe "SOMETHING_NEW"
            error.retryable shouldBe true // 500 is retryable by status
        }

        test("should map 403 to a non-retryable ServiceProblem") {
            val body = """{"errorCode":"FORBIDDEN","message":"Access denied"}"""
            failureFor(403, body).shouldBeInstanceOf<BackendException.ServiceProblem>().retryable shouldBe false
        }
    }

    context("transport failures") {
        test("should map SocketTimeoutException to Timeout") {
            shouldThrow<BackendException.Timeout> {
                backendCall<Unit> { throw SocketTimeoutException("read timed out") }
            }
        }

        test("should map a call timeout (InterruptedIOException) to Timeout") {
            shouldThrow<BackendException.Timeout> {
                backendCall<Unit> { throw InterruptedIOException("timeout") }
            }
        }

        test("should map UnknownHostException to Network") {
            shouldThrow<BackendException.Network> {
                backendCall<Unit> { throw UnknownHostException("no host") }
            }
        }

        test("should map ConnectException to Network") {
            shouldThrow<BackendException.Network> {
                backendCall<Unit> { throw ConnectException("refused") }
            }
        }

        test("should map anything else to Unexpected") {
            shouldThrow<BackendException.Unexpected> {
                backendCall<Unit> { throw IllegalStateException("boom") }
            }
        }

        test("should rethrow CancellationException instead of mapping it") {
            shouldThrow<CancellationException> {
                backendCall<Unit> { throw CancellationException("cancelled") }
            }
        }

        test("should time out against a slow server through OkHttp") {
            server.enqueue(MockResponse.Builder().code(200).headersDelay(500, TimeUnit.MILLISECONDS).build())
            val client = OkHttpClient.Builder().readTimeout(100, TimeUnit.MILLISECONDS).build()
            shouldThrow<BackendException.Timeout> { backendCall { probeApi(server, client).probe() } }
        }
    }

    context("successful status with a body that breaks the contract") {
        mapOf(
            "unexpected object" to """{"unexpected": true}""",
            "missing data"      to """{"code": "X", "message": "m"}""",
            "not json"          to "<html>maintenance</html>",
            "empty body"        to "",
        ).forEach { (name, body) ->
            test("should map a 200 with $name to InvalidResponse") {
                failureFor(200, body).shouldBeInstanceOf<BackendException.InvalidResponse>()
            }
        }
    }
})
