package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheKey
import il.soulSalttrader.shabbattimes.model.Coordinates
import java.time.LocalDate
import java.time.ZoneId

internal data class SolarTimesCacheKey(
    override val value: String,
    val date: LocalDate,
    /** The cell center: the coordinates the delegate is asked with. */
    val coordinates: Coordinates,
    val timeZone: ZoneId,
) : CacheKey {
    companion object {
        const val VERSION = 1
    }
}
