package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class FakeSavedLocationsRepository(vararg initial: SavedLocation) : SavedLocationsRepository {
    override val locations = MutableStateFlow(initial.toList())

    override suspend fun save(location: SavedLocation) {
        locations.update { current -> current.filterNot { it.id == location.id } + location }
    }

    override suspend fun remove(location: SavedLocation) = removeById(location.id)

    override suspend fun removeById(id: String) {
        locations.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun reorder(locations: List<SavedLocation>) {
        this.locations.value = locations
    }
}
