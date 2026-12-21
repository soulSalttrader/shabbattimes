package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.support.ContractFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.serialization.json.decodeFromJsonElement

class BackendSolarTimesMapperTest : FunSpec({
        fun data(name: String) = JsonConfig.json
            .decodeFromJsonElement<BackendSuccessResponse<BackendSolarTimesResponse>>(
                ContractFixtures.byId(name).body
            ).data

        context("recorded fixtures") {
            test("should map a regular day") {
                val t = data("solartimes/v1/success-regular-day").toDomain()
                t.date shouldBe LocalDate.of(2026, 11, 20)
                t.zoneOffset shouldBe ZoneOffset.ofHours(1)
                t.sunset shouldBe Instant.parse("2026-11-20T14:59:00Z")
                t.dusk shouldBe Instant.parse("2026-11-20T15:35:00Z")
                t.nauticalTwilightEnd shouldBe Instant.parse("2026-11-20T16:12:00Z")
            }

            test("should map polar day to null times") {
                val t = data("solartimes/v1/success-polar-day-null-times").toDomain()
                listOf(t.sunset, t.dusk, t.nauticalTwilightEnd).forEach { it shouldBe null }
            }

            test("should map +05:30") {
                data("solartimes/v1/success-offset-plus-0530").toDomain().zoneOffset shouldBe ZoneOffset.ofHoursMinutes(5, 30)
            }

            test("should map +05:45") {
                data("solartimes/v1/success-offset-plus-0545").toDomain().zoneOffset shouldBe ZoneOffset.ofHoursMinutes(5, 45)
            }

            ContractFixtures.all("success-").forEach { f ->
                test("should map every success fixture: ${f.id}") {
                    val dto = data(f.id)
                    dto.toDomain().zoneOffset.totalSeconds shouldBe dto.utcOffset * 60
                }
            }
        }

        context("invalid data") {
            val valid = data("solartimes/v1/success-regular-day")

            test("should reject an unparseable instant") {
                shouldThrow<BackendException.InvalidResponse> { valid.copy(sunset = "nonsense").toDomain() }
            }

            test("should reject a local time without zone") {
                shouldThrow<BackendException.InvalidResponse> { valid.copy(dusk = "2026-11-20T15:59:00").toDomain() }
            }

            test("should reject an invalid date") {
                shouldThrow<BackendException.InvalidResponse> { valid.copy(date = "2026-13-45").toDomain() }
            }

            test("should reject an out-of-range offset") {
                shouldThrow<BackendException.InvalidResponse> { valid.copy(utcOffset = 100_000).toDomain() }
            }
        }
    }
)
