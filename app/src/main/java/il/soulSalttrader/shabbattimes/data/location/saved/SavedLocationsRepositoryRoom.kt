package il.soulSalttrader.shabbattimes.data.location.saved

import il.soulSalttrader.shabbattimes.di.ApplicationScope
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SavedLocationsRepositoryRoom @Inject constructor(
    private val dao: SavedLocationDao,
    @param:ApplicationScope private val scope: CoroutineScope,
) : SavedLocationsRepository {

    override val locations: StateFlow<List<SavedLocation>> =
        dao.observeAll()
            .map { list -> list.map { it.toDomain() } }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    override suspend fun save(location: SavedLocation) {
        dao.insertWithOrder(location.toEntity(0))
    }

    override suspend fun reorder(locations: List<SavedLocation>) {
        val entities = locations.mapIndexed { index, loc ->
            loc.toEntity(sortOrder = index)
        }
        dao.upsertAll(entities)
    }

    override suspend fun remove(location: SavedLocation) =
        dao.deleteById(location.id)

    override suspend fun removeById(id: String) = dao.deleteById(id)
}
