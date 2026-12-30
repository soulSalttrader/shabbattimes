package il.soulSalttrader.shabbattimes.data.location.current

import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class CurrentLocationRepositoryInMemory @Inject constructor() : CurrentLocationRepository {
    private val _location = MutableStateFlow<SavedLocation?>(null)
    override val location: StateFlow<SavedLocation?> = _location

    override suspend fun update(location: SavedLocation?) {
        _location.value = location
    }
}
