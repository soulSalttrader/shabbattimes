package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.support.enqueueFixture
import il.soulSalttrader.shabbattimes.remote.backend.support.enqueueJson
import il.soulSalttrader.shabbattimes.remote.backend.testRetrofit
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import mockwebserver3.MockWebServer
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers

class BackendAutocompleteRepositoryTest : FunSpec({
    lateinit var server: MockWebServer

    beforeEach { server = MockWebServer().apply { start() } }
    afterEach { server.close() }

    fun repository(
        api: BackendAutocompleteApi = testRetrofit(server).create(BackendAutocompleteApi::class.java),
        language: String = "en",
    ) = BackendAutocompleteRepository(api, Dispatchers.Unconfined) { language }

    suspend fun failure(fixture: String): Throwable? {
        server.enqueueFixture(fixture)
        return repository().autocomplete("jer").shouldBeInstanceOf<NetworkResult.Failure>().cause
    }

    context("query") {
        test("should call the v1 endpoint with the text and the backend language") {
            server.enqueueFixture("autocomplete/v1/success-empty")

            repository(language = "iw").autocomplete("tel aviv")

            val url = server.takeRequest().url
            url.encodedPath shouldBe "/v1/geocoding/autocomplete"
            url.queryParameterNames shouldBe setOf("text", "lang")
            url.queryParameter("text") shouldBe "tel aviv"
            url.queryParameter("lang") shouldBe "he"
        }
    }

    context("success") {
        test("should return the suggestions") {
            server.enqueueFixture("autocomplete/v1/success-multiple-results")

            val result = repository().autocomplete("jer")

            result.shouldBeInstanceOf<NetworkResult.Success<List<LocationSuggestion>>>()
                .data.shouldNotBeEmpty()
        }

        test("should treat no matches as a success") {
            server.enqueueFixture("autocomplete/v1/success-empty")

            repository().autocomplete("qqqqqqqq") shouldBe NetworkResult.Success(emptyList())
        }
    }

    context("failures") {
        test("should fail with InvalidRequest on a rejected query") {
            failure("autocomplete/v1/error-invalid-language")
                .shouldBeInstanceOf<BackendException.InvalidRequest>()
        }

        test("should fail with RateLimited on 429") {
            failure("common/v1/error-rate-limited").shouldBeInstanceOf<BackendException.RateLimited>()
        }

        test("should fail with ServiceProblem on an unusable provider response") {
            failure("autocomplete/v1/error-remote-invalid-response")
                .shouldBeInstanceOf<BackendException.ServiceProblem>()
        }

        test("should fail with InvalidResponse on a result without a time zone") {
            server.enqueueJson(
                200,
                """{"code":"X","message":"m","data":[{"latitude":1.0,"longitude":2.0,"cityName":"A"}]}""",
            )

            repository().autocomplete("jer").shouldBeInstanceOf<NetworkResult.Failure>()
                .cause.shouldBeInstanceOf<BackendException.InvalidResponse>()
        }

        test("should rethrow cancellation") {
            val cancelling = object : BackendAutocompleteApi {
                override suspend fun autocomplete(
                    text: String,
                    lang: String,
                ): BackendSuccessResponse<List<BackendAutocompleteResponse>> =
                    throw CancellationException("cancelled")
            }

            shouldThrow<CancellationException> { repository(api = cancelling).autocomplete("jer") }
        }
    }
})
