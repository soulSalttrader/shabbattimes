package il.soulSalttrader.shabbattimes.remote.backend.support

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendErrorResponse
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.decodeFromJsonElement

private val ERROR_STATUSES = setOf(400, 401, 403, 404, 429, 500, 502, 503, 504)

internal fun ContractFixture.shouldBeErrorEnvelope() {
    status shouldBeIn ERROR_STATUSES

    val response = JsonConfig.json.decodeFromJsonElement<BackendErrorResponse>(body)
    response.errorCode.isNotBlank() shouldBe true
}
