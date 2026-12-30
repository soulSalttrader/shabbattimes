package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeCurrentLocationRepository(
    initial: SavedLocation? = null,
) : CurrentLocationRepository {
    override val location = MutableStateFlow(initial)

    override suspend fun update(location: SavedLocation?) {
        this.location.value = location
    }
}
