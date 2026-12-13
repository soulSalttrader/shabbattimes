package il.soulSalttrader.shabbattimes.infrastructure.cache

data class GridCell(
    val decimals: Int,
    val latitudeUnits: Long,
    val longitudeUnits: Long,
    val centerLatitude: Double,
    val centerLongitude: Double,
) {
    /** Unique per cell AND precision: the same units at another precision are another place. */
    val keyPart: String get() = "$decimals:$latitudeUnits:$longitudeUnits"
}
