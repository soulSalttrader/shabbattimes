package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.di.Persisted
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.model.SaveLocationResult
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import jakarta.inject.Inject

class SaveLocationUseCase @Inject constructor(
    @param:Persisted private val savedLocationsRepository: SavedLocationsRepository,
) {
    suspend operator fun invoke(resolved: ResolvedLocation): SaveLocationResult {
        if (savedLocationsRepository.isLimitReached()) return SaveLocationResult.LimitReached
        savedLocationsRepository.save(
            SavedLocation(
                id = resolved.id,
                name = resolved.name,
                coordinates = resolved.coordinates,
                timeZoneId = resolved.timeZoneId,
            ),
        )
        return SaveLocationResult.Success
    }
}
