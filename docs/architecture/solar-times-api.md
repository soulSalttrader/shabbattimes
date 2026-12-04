# Solar Times API

The app retrieves daily solar times from its Ktor backend, which integrates with an external solar-times provider.
The response includes sunset, nautical twilight end, and UTC offset.

## Example API response

The API returns a comprehensive set of solar and twilight events in a single JSON object.

```kotlin
{
  "request": "/v1/astronomy/solartimes?lat=49.1951&lng=16.6068&date=2026-11-20&timezone=Europe%2FPrague",
  "status": 200,
  "body": {
    "code": "SOLARTIMES_PROVIDED",
    "message": "Solar times provided successfully",
    "data": {
      "date": "2026-11-20",
      "utcOffset": 60,
      "elevation": 237,
      "sunset": "2026-11-20T14:59:00Z",
      "dusk": "2026-11-20T15:35:00Z",
      "nauticalTwilightEnd": "2026-11-20T16:12:00Z"
    }
  }
}
```

## DTO and domain mapping

DTOs map the external JSON structure to internal Kotlin types before they are converted to domain models.

```kotlin
@Serializable
data class BackendSolarTimesResponse(
    val date: String,
    val utcOffset: Int,
    val sunset: String? = null,
    val dusk: String? = null,
    val nauticalTwilightEnd: String? = null,
)

@Serializable
data class GeoapifyResponseDto(
    val results: List<GeoapifyResultDto>? = null,
    val status: String? = null,
    val query: GeoapifyQuery? = null
)

@Serializable
data class GeoapifyResultDto(
    @SerialName("lat") val latitude: Double? = null,
    @SerialName("lon") val longitude: Double? = null,
    val timezone: GeoapifyTimezone? = null,
// ...
)
```

## `GetHalachicTimesUseCase` fetches specific solar times for
- upcoming Friday → used to compute candle lighting
- upcoming Saturday → used to compute Havdalah

Dates are provided by `ShabbatCalendar` — injected and testable:
```kotlin
interface ShabbatCalendar {
    fun upcomingCandleLightingDate(): LocalDate
    fun upcomingHavdalahDate(): LocalDate
}
```

`SolarTimesRepository` only fetches solar times for a given `SolarTimesRequest` — it has no knowledge of Shabbat, candle lighting, or havdalah concepts.
