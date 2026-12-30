package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.di.InMemory
import il.soulSalttrader.shabbattimes.di.Persisted
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import javax.inject.Inject

/**
 * Forgets the GPS location.
 * Only for a confirmed "no place here", never for loading or failure.
 * */
class ClearGpsLocationUseCase @Inject constructor(
    @param:InMemory private val currentLocationRepository: CurrentLocationRepository,
    @param:Persisted private val savedLocationsRepository: SavedLocationsRepository,
) {
    suspend operator fun invoke() {
        currentLocationRepository.update(null)
        savedLocationsRepository.removeById(SavedLocation.GPS_ID)
    }
}
