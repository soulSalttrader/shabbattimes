package il.soulSalttrader.shabbattimes.remote.backend.support

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class SuccessEnvelopeTest : FunSpec({
    test("should find success fixtures") { ContractFixtures.all("success-").isNotEmpty() shouldBe true }

    ContractFixtures.all("success-").forEach { f ->
        test("should parse ${f.id} as a BackendSuccessResponse envelope") { f.shouldBeSuccessEnvelope() }
    }

    context("the envelope check") {
        fun fixture(body: String) =
            ContractFixture("test/v1/success-x", 200, Json.parseToJsonElement(body).jsonObject)

        test("should accept an object") {
            fixture("""{"code":"X","message":"m","data":{"a":1}}""").shouldBeSuccessEnvelope()
        }

        test("should accept an array") {
            fixture("""{"code":"X","message":"m","data":[{"a":1}]}""").shouldBeSuccessEnvelope()
        }

        test("should accept an empty array as 'no matches'") {
            fixture("""{"code":"X","message":"m","data":[]}""").shouldBeSuccessEnvelope()
        }

        test("should reject an empty object") {
            shouldThrow<AssertionError> { fixture("""{"code":"X","message":"m","data":{}}""").shouldBeSuccessEnvelope() }
        }

        test("should reject null data") {
            shouldThrow<AssertionError> { fixture("""{"code":"X","message":"m","data":null}""").shouldBeSuccessEnvelope() }
        }

        test("should reject a missing data") {
            shouldThrow<SerializationException> { fixture("""{"code":"X","message":"m"}""").shouldBeSuccessEnvelope() }
        }
    }
})
