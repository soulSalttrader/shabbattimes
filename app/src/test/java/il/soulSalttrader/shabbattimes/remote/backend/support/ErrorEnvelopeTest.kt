package il.soulSalttrader.shabbattimes.remote.backend.support

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalSerializationApi::class)
class ErrorEnvelopeTest : FunSpec({
    test("should find error fixtures") {
        ContractFixtures.errors().isNotEmpty() shouldBe true
    }

    ContractFixtures.errors().forEach { f ->
        test("should parse ${f.id} as a BackendErrorResponse envelope") {
            f.shouldBeErrorEnvelope()
        }
    }

    context("the envelope check") {
        fun fixture(body: String, status: Int = 400) =
            ContractFixture(
                "test/v1/error-x",
                status,
                Json.parseToJsonElement(body).jsonObject,
            )

        test("should accept an error envelope") {
            fixture("""{"errorCode":"INVALID_REQUEST","message":"Invalid request"}""").shouldBeErrorEnvelope()
        }

        test("should reject a success status") {
            shouldThrow<AssertionError> {
                fixture(
                    """{"errorCode":"INVALID_REQUEST","message":"Invalid request"}""",
                    status = 200,
                ).shouldBeErrorEnvelope()
            }
        }

        test("should reject a missing error code") {
            shouldThrow<MissingFieldException> {
                fixture("""{"message":"Invalid request"}""").shouldBeErrorEnvelope()
            }
        }

        test("should reject a blank error code") {
            shouldThrow<AssertionError> {
                fixture("""{"errorCode":" ","message":"Invalid request"}""").shouldBeErrorEnvelope()
            }
        }

        test("should reject a missing message") {
            shouldThrow<MissingFieldException> {
                fixture("""{"errorCode":"INVALID_"}""").shouldBeErrorEnvelope()
            }
        }
    }
})
