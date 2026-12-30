package il.soulSalttrader.shabbattimes.data.location.saved

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import il.soulSalttrader.shabbattimes.common.constants.LocationConfig.MAX_SAVED_LOCATIONS
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation.Companion.GPS_ID
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY sortOrder ASC")
    suspend fun getAll(): List<SavedLocationEntity>

    @Upsert
    suspend fun upsertAll(entities: List<SavedLocationEntity>)

    @Upsert
    suspend fun upsert(entity: SavedLocationEntity)

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT MAX(sortOrder) FROM saved_locations")
    suspend fun getMaxSortOrder(): Int?

    @Query("SELECT MIN(sortOrder) FROM saved_locations")
    suspend fun getMinSortOrder(): Int?

    @Query("SELECT * FROM saved_locations WHERE id = :id")
    suspend fun getById(id: String): SavedLocationEntity?

    @Query("SELECT COUNT(*) FROM saved_locations")
    suspend fun getCount(): Int

    @Transaction
    suspend fun insertWithOrder(entity: SavedLocationEntity) {
        val existing = getById(entity.id)
        when {
            // an update never moves a card, GPS included
            existing != null -> upsert(entity.copy(sortOrder = existing.sortOrder))
            // a new GPS card goes first and is not subject to the limit
            entity.id == GPS_ID -> upsert(entity.copy(sortOrder = (getMinSortOrder() ?: 0) - 1))
            getCount() >= MAX_SAVED_LOCATIONS -> return
            else -> upsert(entity.copy(sortOrder = (getMaxSortOrder() ?: -1) + 1))
        }
    }
}
