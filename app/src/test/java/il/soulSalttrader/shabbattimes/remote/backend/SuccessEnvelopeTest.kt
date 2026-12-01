package il.soulSalttrader.shabbattimes.remote.backend

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class SuccessEnvelopeTest : FunSpec({
    test("should find success fixtures") { ContractFixtures.all("success-").isNotEmpty() shouldBe true }

    ContractFixtures.all("success-").forEach { f ->
        test("should parse ${f.name} as an BackendSuccessResponse envelope") {
            f.status shouldBe 200
            val response = JsonConfig.json.decodeFromJsonElement<BackendSuccessResponse<JsonObject>>(f.body)
            response.code.isNotBlank() shouldBe true
            response.data.isNotEmpty() shouldBe true
        }
    }
})
