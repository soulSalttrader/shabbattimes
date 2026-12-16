package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

import jakarta.inject.Inject

/**
 * Marks every cached solar time as needing a reload.
 * Old values stay as a fallback if the reload fails.
 * */
class InvalidateSolarTimesUseCase @Inject constructor(
    private val cacheControl: SolarTimesCacheControl,
) {
    operator fun invoke() = cacheControl.invalidate()
}
