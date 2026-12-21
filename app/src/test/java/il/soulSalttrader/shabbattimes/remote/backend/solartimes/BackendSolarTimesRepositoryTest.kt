package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.support.enqueueFixture
import il.soulSalttrader.shabbattimes.remote.backend.support.enqueueJson
import il.soulSalttrader.shabbattimes.remote.backend.testRetrofit
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers

class BackendSolarTimesRepositoryTest : FunSpec({
    val query = SolarTimesQuery(
        date = LocalDate.of(2026, 11, 20),
        coordinates = Coordinates(latitude = 49.1951, longitude = 16.6068),
        timeZone = ZoneId.of("Europe/Prague"),
    )

    lateinit var server: MockWebServer
    lateinit var repository: BackendSolarTimesRepository

    fun repositoryFor(client: OkHttpClient = OkHttpClient()) = BackendSolarTimesRepository(
        api = testRetrofit(server, client).create(BackendSolarTimesApi::class.java),
        dispatcher = Dispatchers.Unconfined,
    )

    beforeEach {
        server = MockWebServer().apply { start() }
        repository = repositoryFor()
    }

    afterEach {
        runCatching { server.close() } // one test closes it early
    }

    suspend fun failure(): BackendException =
        repository.getSolarTimes(query)
            .shouldBeInstanceOf<NetworkResult.Failure>()
            .cause.shouldBeInstanceOf<BackendException>()

    context("query") {
        test("should call the v1 endpoint with exactly the four required parameters") {
            server.enqueueFixture("solartimes/v1/success-regular-day")
            repository.getSolarTimes(query)

            val url = server.takeRequest().url
            url.encodedPath shouldBe "/v1/astronomy/solartimes"
            url.queryParameterNames shouldBe setOf("lat", "lng", "date", "timezone") // no time_format, no elevation
            url.queryParameter("lat") shouldBe "49.1951"
            url.queryParameter("lng") shouldBe "16.6068"
            url.queryParameter("date") shouldBe "2026-11-20"
            url.queryParameter("timezone") shouldBe "Europe/Prague"
        }

        test("should send the date as ISO yyyy-MM-dd regardless of locale") {
            server.enqueueFixture("solartimes/v1/success-regular-day")
            val previous = Locale.getDefault()
            try {
                Locale.setDefault(Locale.forLanguageTag("ar-SA"))
                repository.getSolarTimes(query.copy(date = LocalDate.of(2026, 3, 5)))
            } finally {
                Locale.setDefault(previous)
            }
            server.takeRequest().url.queryParameter("date") shouldBe "2026-03-05"
        }
    }

    context("success") {
        test("should map the regular-day fixture to SolarTimes") {
            server.enqueueFixture("solartimes/v1/success-regular-day")

            val result = repository.getSolarTimes(query).shouldBeInstanceOf<NetworkResult.Success<*>>()

            // values from success-regular-day.json
            result.data shouldBe SolarTimes(
                date = LocalDate.of(2026, 11, 20),
                sunset = Instant.parse("2026-11-20T14:59:00Z"),
                dusk = Instant.parse("2026-11-20T15:35:00Z"),
                nauticalTwilightEnd = Instant.parse("2026-11-20T16:12:00Z"),
                zoneOffset = ZoneOffset.ofHours(1),
            )
        }

        test("should map polar day to a success with null times") {
            server.enqueueFixture("solartimes/v1/success-polar-day-null-times")

            val data = repository.getSolarTimes(query)
                .shouldBeInstanceOf<NetworkResult.Success<*>>().data as SolarTimes

            listOf(data.sunset, data.dusk, data.nauticalTwilightEnd).forEach { it shouldBe null }
        }
    }

    context("failures") {
        test("should fail with InvalidRequest on 400 and keep the field errors") {
            server.enqueueFixture("solartimes/v1/error-invalid-timezone")

            val error = failure().shouldBeInstanceOf<BackendException.InvalidRequest>()

            error.fieldErrors.map { it.field to it.code } shouldBe listOf("timezone" to "INVALID_TIMEZONE")
            error.traceId shouldBe "00000000-0000-0000-0000-000000000000"
        }

        test("should fail with RateLimited and the Retry-After seconds on 429 without a body") {
            server.enqueueJson(429, "", "Retry-After" to "30")

            failure().shouldBeInstanceOf<BackendException.RateLimited>().retryAfterSeconds shouldBe 30
        }

        test("should fail with a retryable ServiceProblem on 503") {
            server.enqueueFixture("common/v1/error-service-unavailable")

            val error = failure().shouldBeInstanceOf<BackendException.ServiceProblem>()

            error.httpStatus shouldBe 503
            error.errorCode shouldBe "SERVICE_UNAVAILABLE"
            error.retryable shouldBe true
        }

        test("should fail with a non-retryable ServiceProblem on a rejected provider call") {
            server.enqueueFixture("solartimes/v1/error-remote-rejected")

            failure().shouldBeInstanceOf<BackendException.ServiceProblem>().retryable shouldBe false
        }

        test("should fail with InvalidResponse on a 200 whose data is incomplete") {
            server.enqueueJson(200, """{"code":"SOLARTIMES_PROVIDED","message":"m","data":{}}""")

            failure().shouldBeInstanceOf<BackendException.InvalidResponse>()
        }

        test("should fail with InvalidResponse on a 200 with an unparseable time") {
            server.enqueueJson(
                200,
                """{"code":"X","message":"m","data":{"date":"2026-11-20","utcOffset":60,"sunset":"nonsense"}}""",
            )

            failure().shouldBeInstanceOf<BackendException.InvalidResponse>()
        }

        test("should fail with Network when the server is gone") {
            server.close()

            failure().shouldBeInstanceOf<BackendException.Network>()
        }

        test("should fail with Timeout when the server answers too slowly") {
            val slow = OkHttpClient.Builder().readTimeout(100, TimeUnit.MILLISECONDS).build()
            server.enqueue(MockResponse.Builder().code(200).headersDelay(500, TimeUnit.MILLISECONDS).build())
            val result = repositoryFor(slow).getSolarTimes(query)

            result.shouldBeInstanceOf<NetworkResult.Failure>().cause.shouldBeInstanceOf<BackendException.Timeout>()
        }

        test("should rethrow cancellation instead of returning a failure") {
            val cancelling = object : BackendSolarTimesApi {
                override suspend fun getSolarTimes(
                    lat: Double,
                    lng: Double,
                    date: String,
                    timezone: String,
                ): BackendSuccessResponse<BackendSolarTimesResponse> = throw CancellationException("cancelled")
            }

            shouldThrow<CancellationException> {
                BackendSolarTimesRepository(cancelling, Dispatchers.Unconfined).getSolarTimes(query)
            }
        }
    }
})
