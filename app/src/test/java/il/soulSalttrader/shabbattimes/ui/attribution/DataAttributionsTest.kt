package il.soulSalttrader.shabbattimes.ui.attribution

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly

class DataAttributionsTest : FunSpec({
    context("geocoding") {
        test("should credit Geoapify and OpenStreetMap with links") {
            DataAttributions.geocoding.map { it.url } shouldContainExactly listOf(
                "https://www.geoapify.com",
                "https://www.openstreetmap.org/copyright",
            )
        }
    }

    context("solartimes") {
        test("should credit solar times with links") {
            DataAttributions.solarTimes.map { it.url } shouldContainExactly listOf(
                "https://sunrisesunset.io",
            )
        }
    }
})
