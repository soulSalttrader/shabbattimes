package il.soulSalttrader.shabbattimes.core.domain.repository

import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import kotlinx.coroutines.flow.StateFlow

interface CurrentLocationRepository {
    val location: StateFlow<SavedLocation?>
    suspend fun update(location: SavedLocation?)
}
