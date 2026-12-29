package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

internal fun reverseResponse(
    latitude: Double = 31.7788472,
    longitude: Double = 35.2257856,
    cityName: String? = "Jerusalem",
    locationName: String? = "Old City",
    countryCode: String? = "il",
    fullAddress: String? = "Jerusalem, Israel",
    timezone: String = "Asia/Jerusalem",
) = BackendReverseResponse(
    latitude = latitude,
    longitude = longitude,
    cityName = cityName,
    locationName = locationName,
    countryCode = countryCode,
    fullAddress = fullAddress,
    timezone = timezone,
)
