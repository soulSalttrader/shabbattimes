package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import kotlinx.serialization.Serializable

@Serializable
data class BackendAutocompleteResponse(
    val latitude: Double,
    val longitude: Double,
    val cityName: String? = null,
    val locationName: String? = null,
    val countryCode: String? = null,
    val fullAddress: String? = null,
    val timezone: String,
)
