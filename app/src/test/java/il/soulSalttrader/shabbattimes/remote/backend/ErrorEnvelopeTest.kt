package il.soulSalttrader.shabbattimes.remote.backend

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendErrorResponse
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.decodeFromJsonElement

class ErrorEnvelopeTest : FunSpec({
    test("should find error fixtures") {
        ContractFixtures.errors().isNotEmpty() shouldBe true
    }

    ContractFixtures.errors().forEach { fixture ->
        test("should parse ${fixture.name} as a BackendErrorResponse envelope") {
            fixture.status shouldBeIn listOf(400, 401, 403, 404, 429, 500, 502, 503, 504)
            val response = JsonConfig.json.decodeFromJsonElement<BackendErrorResponse>(fixture.body)

            response.errorCode.isNotBlank() shouldBe true
        }
    }
})
