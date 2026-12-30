package il.soulSalttrader.shabbattimes.data

import il.soulSalttrader.shabbattimes.common.constants.LocationConfig.MAX_SAVED_LOCATIONS
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation.Companion.GPS_ID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class SavedLocationDaoInsertWithOrderTest : FunSpec({
    suspend fun FakeSavedLocationDao.ids() = getAll().map { it.id }

    context("GPS location") {
        test("should keep its position when updated") {
            val dao = FakeSavedLocationDao()
            dao.upsertAll(listOf(savedEntity("a", 0), savedEntity(GPS_ID, 1), savedEntity("b", 2)))
            dao.insertWithOrder(savedEntity(GPS_ID, name = "new city"))

            dao.ids().shouldContainExactly("a", GPS_ID, "b")
            dao.getById(GPS_ID)?.name shouldBe "new city"
        }

        test("should be placed first when new") {
            val dao = FakeSavedLocationDao()
            dao.upsertAll(listOf(savedEntity("a", 0), savedEntity("b", 1)))
            dao.insertWithOrder(savedEntity(GPS_ID))

            dao.ids().shouldContainExactly(GPS_ID, "a", "b")
        }

        test("should be added even when the limit is reached") {
            val dao = FakeSavedLocationDao()
            dao.upsertAll(List(MAX_SAVED_LOCATIONS) { savedEntity("saved$it", it) })
            dao.insertWithOrder(savedEntity(GPS_ID))

            dao.getCount() shouldBe MAX_SAVED_LOCATIONS + 1
        }
    }

    context("other locations") {
        test("should be appended after a GPS location with a negative order") {
            val dao = FakeSavedLocationDao()
            dao.insertWithOrder(savedEntity(GPS_ID))
            dao.insertWithOrder(savedEntity("a"))

            dao.ids().shouldContainExactly(GPS_ID, "a")
        }
    }
})
