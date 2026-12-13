package il.soulSalttrader.shabbattimes.infrastructure.cache

internal data class GridVector(
    val decimals: Int,
    val latitude: Double,
    val longitude: Double,
    val latitudeUnits: Long,
    val longitudeUnits: Long,
    val centerLatitude: Double,
    val centerLongitude: Double,
) {
    fun expectedCell() = GridCell(decimals, latitudeUnits, longitudeUnits, centerLatitude, centerLongitude)
}

// Hand-derived from (x * 10^decimals).roundToLong().
// Ties use exactly representable binary fractions.
internal val gridVectors = listOf(
    // Brno at every precision
    GridVector(0, 49.1951, 16.6068, 49, 17, 49.0, 17.0),
    GridVector(1, 49.1951, 16.6068, 492, 166, 49.2, 16.6),
    GridVector(2, 49.1951, 16.6068, 4920, 1661, 49.2, 16.61),
    GridVector(3, 49.1951, 16.6068, 49195, 16607, 49.195, 16.607),
    GridVector(4, 49.1951, 16.6068, 491951, 166068, 49.1951, 16.6068),
    GridVector(5, 49.1951, 16.6068, 4919510, 1660680, 49.1951, 16.6068),
    // negative coordinates
    GridVector(2, -33.8688, 151.2093, -3387, 15121, -33.87, 151.21),
    // ties round towards positive infinity, not to even
    GridVector(0, 0.5, 0.5, 1, 1, 1.0, 1.0),
    GridVector(0, 1.5, 1.5, 2, 2, 2.0, 2.0),
    GridVector(0, 2.5, 2.5, 3, 3, 3.0, 3.0),
    GridVector(0, -0.5, -0.5, 0, 0, 0.0, 0.0), // 0.0, never -0.0 (GridCell equality compares doubles bitwise)
    GridVector(0, -1.5, -1.5, -1, -1, -1.0, -1.0),
    GridVector(0, -2.5, -2.5, -2, -2, -2.0, -2.0),
    GridVector(1, 0.25, 0.25, 3, 3, 0.3, 0.3),
    GridVector(1, -0.25, -0.25, -2, -2, -0.2, -0.2),
    GridVector(2, 0.125, 0.125, 13, 13, 0.13, 0.13),
    GridVector(2, -0.125, -0.125, -12, -12, -0.12, -0.12),
    // origin (the GPS fixture), poles and the antimeridian
    GridVector(3, 0.0, 0.0, 0, 0, 0.0, 0.0),
    GridVector(3, -90.0, 0.0, -90000, 0, -90.0, 0.0),
    GridVector(2, 90.0, 180.0, 9000, 18000, 90.0, 180.0),
    GridVector(0, -90.0, -180.0, -90, -180, -90.0, -180.0),
)
