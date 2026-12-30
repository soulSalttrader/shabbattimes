package il.soulSalttrader.shabbattimes.data

import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationDao
import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class FakeSavedLocationDao : SavedLocationDao {
    private val rows = MutableStateFlow<Map<String, SavedLocationEntity>>(emptyMap())

    private fun Map<String, SavedLocationEntity>.sorted() = values.sortedBy { it.sortOrder }

    override fun observeAll(): Flow<List<SavedLocationEntity>> = rows.map { it.sorted() }
    override suspend fun getAll() = rows.value.sorted()
    override suspend fun upsertAll(entities: List<SavedLocationEntity>) {
        rows.update { current -> current + entities.associateBy { it.id } }
    }
    override suspend fun upsert(entity: SavedLocationEntity) = upsertAll(listOf(entity))
    override suspend fun deleteById(id: String) = rows.update { it - id }
    override suspend fun getMaxSortOrder() = rows.value.values.maxOfOrNull { it.sortOrder }
    override suspend fun getMinSortOrder() = rows.value.values.minOfOrNull { it.sortOrder }
    override suspend fun getById(id: String) = rows.value[id]
    override suspend fun getCount() = rows.value.size
}
