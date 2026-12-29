package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class BackendReverseMapperTest : FunSpec({
    val requested = Coordinates(31.7788472, 35.2257856)

    context("mapping") {
        test("should return null for no results") {
            emptyList<BackendReverseResponse>().toDomain(requested).shouldBeNull()
        }

        test("should keep the requested coordinates and identify the city by its reference point") {
            val result = listOf(reverseResponse()).toDomain(requested)!!

            result.coordinates shouldBe requested
            result.id shouldBe "il:31.7788:35.2258"
        }

        test("should fall back from city name to location name to full address") {
            listOf(reverseResponse(cityName = null)).toDomain(requested)!!.name shouldBe "Old City"
            listOf(reverseResponse(cityName = null, locationName = null))
                .toDomain(requested)!!.name shouldBe "Jerusalem, Israel"
        }
    }

    context("unusable response") {
        test("should fail for a fixed offset zone") {
            shouldThrow<BackendException.InvalidResponse> {
                listOf(reverseResponse(timezone = "+01:00")).toDomain(requested)
            }
        }

        test("should fail for out of range coordinates in any result") {
            shouldThrow<BackendException.InvalidResponse> {
                listOf(reverseResponse(), reverseResponse(latitude = 91.0)).toDomain(requested)
            }
        }
    }
})
