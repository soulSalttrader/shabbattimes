package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.support.ContractFixtures
import il.soulSalttrader.shabbattimes.remote.backend.support.enqueueFixture
import il.soulSalttrader.shabbattimes.remote.backend.testRetrofit
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import mockwebserver3.MockWebServer
import kotlinx.coroutines.Dispatchers

class BackendReverseRepositoryTest : FunSpec({
    lateinit var server: MockWebServer
    lateinit var repository: BackendReverseRepository

    beforeTest {
        server = MockWebServer().apply { start() }
        repository = BackendReverseRepository(
            api = testRetrofit(server).create(BackendReverseApi::class.java),
            dispatcher = Dispatchers.Unconfined,
            deviceLanguage = { "en" },
        )
    }

    afterTest { server.close() }

    val coordinates = Coordinates(31.7788472,35.2257856)

    context("request") {
        test("should send coordinates and language") {
            server.enqueueFixture("reverse/v1/success-empty")

            repository.reverse(coordinates)

            val url = server.takeRequest().url
            url.encodedPath shouldBe "/v1/geocoding/reverse"
            url.queryParameterNames shouldBe setOf("lat", "lng", "lang")
            url.queryParameter("lat") shouldBe "31.7788"
            url.queryParameter("lng") shouldBe "35.2258"
            url.queryParameter("lang") shouldBe "en"
        }
    }

    context("contract fixtures") {
        test("should parse every success fixture") {
            ContractFixtures.success("reverse").forEach {
                server.enqueueFixture(it.id)
                repository.reverse(coordinates).shouldBeInstanceOf<NetworkResult.Success<ResolvedLocation?>>()
            }
        }

        test("should return null when there is no place") {
            server.enqueueFixture("reverse/v1/success-empty")

            repository.reverse(coordinates) shouldBe NetworkResult.Success(null)
        }

        test("should fail for every error fixture") {
            ContractFixtures.all("error-").filter { it.area == "reverse" }.forEach {
                server.enqueueFixture(it.id)
                repository.reverse(coordinates).shouldBeInstanceOf<NetworkResult.Failure>()
            }
        }
    }
})
