package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import kotlinx.serialization.Serializable

@Serializable
data class BackendSolarTimesResponse(
    val date: String,
    val utcOffset: Int,         // minutes
    val sunset: String? = null, // ISO-8601 UTC, null when the event does not occur
    val dusk: String? = null,
    val nauticalTwilightEnd: String? = null,
)
