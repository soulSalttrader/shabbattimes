package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.normalize
import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.support.ContractFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.util.*
import kotlinx.serialization.json.decodeFromJsonElement

class BackendAutocompleteMapperTest : FunSpec({
    fun data(id: String) = JsonConfig.json
        .decodeFromJsonElement<BackendSuccessResponse<List<BackendAutocompleteResponse>>>(
            ContractFixtures.byId(id).body
        ).data

    fun map(result: BackendAutocompleteResponse) = listOf(result).toDomain().single()

    context("recorded fixtures") {
        ContractFixtures.success("autocomplete").forEach { f ->
            test("should map every result in order: ${f.id}") {
                val dtos = data(f.id)
                val mapped = dtos.toDomain()

                mapped.map { it.location.timeZoneId.id } shouldBe dtos.map { it.timezone }
                mapped.map { it.location.name } shouldBe
                    dtos.map { it.cityName ?: it.locationName ?: it.fullAddress }
            }
        }
    }

    context("location") {
        test("should round the coordinates to 4 decimals and derive the id from them") {
            val location = map(backendAutocompleteResponse()).location

            location.coordinates shouldBe Coordinates(31.7788, 35.2258)
            location.id shouldBe "il:31.7788:35.2258"
        }

        test("should use xx as the id prefix without a country") {
            map(backendAutocompleteResponse(countryCode = null)).location.id shouldBe "xx:31.7788:35.2258"
        }

        test("should keep the sign and pad the decimals") {
            val result = backendAutocompleteResponse(latitude = -0.5, longitude = -70.00004, countryCode = "cl")

            map(result).location.id shouldBe "cl:-0.5000:-70.0000"
        }

        test("should not produce a negative zero") {
            val result = backendAutocompleteResponse(latitude = -0.00001, longitude = 0.0)

            map(result).location.id shouldBe "il:0.0000:0.0000"
        }

        test("should build the same id in any locale") {
            val previous = Locale.getDefault()
            try {
                Locale.setDefault(Locale.forLanguageTag("ar-SA"))
                map(backendAutocompleteResponse()).location.id shouldBe "il:31.7788:35.2258"
            } finally {
                Locale.setDefault(previous)
            }
        }

        listOf(1.00005, -1.00005, -0.00005).forEach { value ->
            test("should round $value like Coordinates.normalize") {
                val result = backendAutocompleteResponse(latitude = value, longitude = value)

                map(result).location.coordinates shouldBe Coordinates(value, value).normalize()
            }
        }
    }

    context("name and description") {
        test("should prefer the city name and describe with the full address") {
            val suggestion = map(backendAutocompleteResponse())

            suggestion.location.name shouldBe "Jerusalem"
            suggestion.description shouldBe "Jerusalem, Israel"
        }

        test("should fall back to the location name") {
            map(backendAutocompleteResponse(cityName = null)).location.name shouldBe "Old City"
        }

        test("should not repeat the full address when it is the name") {
            val suggestion = map(backendAutocompleteResponse(cityName = null, locationName = null))

            suggestion.location.name shouldBe "Jerusalem, Israel"
            suggestion.description shouldBe null
        }
    }

    context("unusable results") {
        listOf("Mars/Olympus", "+01:00", "Z", "").forEach { zone ->
            test("should drop a result with the zone '$zone'") {
                val results = listOf(
                    backendAutocompleteResponse(timezone = zone),
                    backendAutocompleteResponse(cityName = "Haifa"),
                )

                results.toDomain().map { it.location.name } shouldBe listOf("Haifa")
            }
        }

        test("should fail when every result is dropped") {
            shouldThrow<BackendException.InvalidResponse> {
                listOf(backendAutocompleteResponse(timezone = "Mars/Olympus")).toDomain()
            }
        }

        test("should keep an empty list as no matches") {
            emptyList<BackendAutocompleteResponse>().toDomain() shouldBe emptyList()
        }

        test("should fail the whole response on out-of-range coordinates") {
            shouldThrow<BackendException.InvalidResponse> {
                listOf(backendAutocompleteResponse(), backendAutocompleteResponse(latitude = 91.0)).toDomain()
            }
        }
    }
})
