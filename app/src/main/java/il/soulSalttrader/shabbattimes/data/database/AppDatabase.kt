package il.soulSalttrader.shabbattimes.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import il.soulSalttrader.shabbattimes.data.location.current.CurrentLocationDao
import il.soulSalttrader.shabbattimes.data.location.current.CurrentLocationEntity
import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationDao
import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationEntity

@Database(
    entities = [SavedLocationEntity::class, CurrentLocationEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao
    abstract fun currentLocationDao(): CurrentLocationDao
}
