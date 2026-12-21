package il.soulSalttrader.shabbattimes.remote.backend.support

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import io.kotest.assertions.AssertionErrorBuilder.Companion.fail
import io.kotest.matchers.shouldBe
import kotlin.collections.isNotEmpty
import kotlin.text.isNotBlank
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

internal fun ContractFixture.shouldBeSuccessEnvelope() {
    status shouldBe 200
    val response = JsonConfig.json.decodeFromJsonElement<BackendSuccessResponse<JsonElement>>(body)
    response.code.isNotBlank() shouldBe true
    when (val data = response.data) {
        is JsonObject -> data.isNotEmpty() shouldBe true // an empty object carries no answer
        is JsonArray  -> Unit                            // [] is a valid answer: "no matches"
        else          -> fail("data must be an object or an array, was $data")
    }
}
