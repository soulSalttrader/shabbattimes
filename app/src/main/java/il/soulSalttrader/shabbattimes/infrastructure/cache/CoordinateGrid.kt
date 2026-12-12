package il.soulSalttrader.shabbattimes.infrastructure.cache

import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Snaps coordinates to a grid of 10^-[decimals] degrees. The arithmetic is the same expression the backend uses,
 * so the app and the backend agree on which points share a cell.
 */
class CoordinateGrid(val decimals: Int) {
    init {
        require(decimals in DECIMALS_RANGE) { "decimals must be $DECIMALS_RANGE (5 ≈ 1 m), was $decimals" }
    }

    private val scale = 10.0.pow(decimals)

    fun cellOf(latitude: Double, longitude: Double): GridCell {
        require(latitude.isFinite() && longitude.isFinite()) { "coordinates must be finite" }

        // roundToLong rounds ties towards positive infinity
        val latitudeUnits = (latitude * scale).roundToLong()
        val longitudeUnits = (longitude * scale).roundToLong()

        return GridCell(
            decimals = decimals,
            latitudeUnits = latitudeUnits,
            longitudeUnits = longitudeUnits,
            // Long / Double, so a zero is never negative
            centerLatitude = latitudeUnits / scale,
            centerLongitude = longitudeUnits / scale,
        )
    }

    companion object {
        val DECIMALS_RANGE = 0..5
    }
}
