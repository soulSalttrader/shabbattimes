package il.soulSalttrader.shabbattimes.model

import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness

data class HalachicTimes(
    val coordinates: Coordinates,
    val candleLighting: TimeState,
    val havdalah: TimeState,
    /**
     * Stale when either day came from the cache as a fallback.
     * The times are still computed from that data.
     * */
    val freshness: Freshness,
)
