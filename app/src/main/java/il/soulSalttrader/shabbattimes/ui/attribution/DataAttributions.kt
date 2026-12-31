package il.soulSalttrader.shabbattimes.ui.attribution

object DataAttributions {
    val geocoding = listOf(
        Attribution("Geoapify", "https://www.geoapify.com"),
        Attribution("© OpenStreetMap contributors", "https://www.openstreetmap.org/copyright"),
    )

    val solarTimes = listOf(
        Attribution("SunriseSunset.io", "https://sunrisesunset.io"),
    )

    val all = geocoding + solarTimes
}
