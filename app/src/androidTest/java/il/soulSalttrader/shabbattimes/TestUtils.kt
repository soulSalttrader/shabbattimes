package il.soulSalttrader.shabbattimes

import androidx.compose.ui.test.junit4.ComposeTestRule
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.di.FakeSavedLocationModule
import il.soulSalttrader.shabbattimes.model.Coordinates
import java.time.ZoneId
import kotlinx.coroutines.runBlocking

fun addCard(
    rule: ComposeTestRule,
    savedLocationId: String,
    cityName: String = "Brno",
) {
    runBlocking {
        FakeSavedLocationModule.fakeSavedLocations.save(
            SavedLocation(
                id = savedLocationId,
                name = cityName,
                coordinates = Coordinates(0.0, 0.0),
                timeZoneId = ZoneId.systemDefault(),
            ),
        )
    }
    rule.waitForIdle()
}

fun removeCard(
    rule: ComposeTestRule,
    savedLocationId: String,
    cityName: String = "Brno",
) {
    runBlocking {
        FakeSavedLocationModule.fakeSavedLocations.remove(
            SavedLocation(
                id = savedLocationId,
                name = cityName,
                coordinates = Coordinates(0.0, 0.0),
                timeZoneId = ZoneId.systemDefault(),
            ),
        )
    }
    rule.waitForIdle()
}
