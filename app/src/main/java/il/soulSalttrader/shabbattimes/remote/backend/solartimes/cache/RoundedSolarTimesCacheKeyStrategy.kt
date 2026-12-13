package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CoordinateGrid
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery

internal class RoundedSolarTimesCacheKeyStrategy(decimals: Int) : SolarTimesCacheKeyStrategy {
    private val grid = CoordinateGrid(decimals)

    override fun keyFor(query: SolarTimesQuery): SolarTimesCacheKey {
        val cell = grid.cellOf(query.coordinates.latitude, query.coordinates.longitude)

        return SolarTimesCacheKey(
            value = listOf("$NAMESPACE:${SolarTimesCacheKey.VERSION}", cell.keyPart, query.date, query.timeZone.id)
                .joinToString(SEPARATOR),
            date = query.date,
            coordinates = Coordinates(cell.centerLatitude, cell.centerLongitude),
            timeZone = query.timeZone,
        )
    }

    private companion object {
        const val NAMESPACE = "solartimes"
        const val SEPARATOR = "|"
    }
}
