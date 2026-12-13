package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CoordinateGrid
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

internal data class SolarTimesCacheConfig(
    val keyPrecisionDecimals: Int = DEFAULT_KEY_PRECISION_DECIMALS,
    val ttl: Duration = DEFAULT_TTL,
    val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    init {
        require(keyPrecisionDecimals in CoordinateGrid.DECIMALS_RANGE) {
            "keyPrecisionDecimals must be ${CoordinateGrid.DECIMALS_RANGE}, was $keyPrecisionDecimals"
        }
    }

    companion object {
        const val DEFAULT_KEY_PRECISION_DECIMALS = 3 // must match the backend's configured precision
        val DEFAULT_TTL: Duration = 24.hours
        const val DEFAULT_MAX_ENTRIES = 64
    }
}
