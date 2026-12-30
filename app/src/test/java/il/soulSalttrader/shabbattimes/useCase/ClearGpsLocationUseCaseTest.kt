package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull

class ClearGpsLocationUseCaseTest : FunSpec({

    context("clearing the GPS location") {
        test("should remove it from both stores and keep other locations in order") {
            val gps = savedLocation(SavedLocation.GPS_ID)
            val first = savedLocation("first")
            val second = savedLocation("second")
            val current = FakeCurrentLocationRepository(gps)
            val saved = FakeSavedLocationsRepository(first, gps, second)

            ClearGpsLocationUseCase(current, saved)()

            current.location.value.shouldBeNull()
            saved.locations.value.shouldContainExactly(first, second)
        }

        test("should remove the persisted entry when the in-memory store is empty") {
            val saved = FakeSavedLocationsRepository(savedLocation(SavedLocation.GPS_ID))

            ClearGpsLocationUseCase(FakeCurrentLocationRepository(), saved)()

            saved.locations.value.shouldContainExactly()
        }
    }
})
