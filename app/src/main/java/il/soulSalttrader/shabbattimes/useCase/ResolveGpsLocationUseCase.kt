package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.model.distanceTo
import il.soulSalttrader.shabbattimes.network.onFailure
import il.soulSalttrader.shabbattimes.network.onSuccess
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.ReverseRepository
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

class ResolveGpsLocationUseCase @Inject constructor(
    private val reverseRepository: ReverseRepository,
    private val observeGpsLocation: ObserveGpsLocationUseCase,
    private val refreshRequests: GpsRefreshRequests,
) {
    private data class Answer(
        val coordinates: Coordinates,
        val generation: Int,
        val state: GpsResultState,
    )

    private var latestAnswer: Answer? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<GpsResultState> =
        combine(observeGpsLocation(), refreshRequests.generation, ::Pair)
            .flatMapLatest { (location, generation) -> resolve(location, generation) }
            .distinctUntilChanged()

    private fun resolve(
        location: CurrentLocationState,
        generation: Int,
    ): Flow<GpsResultState> = flow {
        val reusable = latestAnswer?.takeIf { it.generation == generation }

        when (location) {
            is CurrentLocationState.Idle -> emit(GpsResultState.Idle)
            is CurrentLocationState.Fetching -> emit(reusable?.state ?: GpsResultState.Loading)
            is CurrentLocationState.Available -> {
                if (reusable != null && reusable.coordinates.distanceTo(location.coordinates) < REUSE_DISTANCE_KM) {
                    emit(reusable.state)
                    return@flow
                }
                emit(GpsResultState.Loading)
                reverseRepository.reverse(location.coordinates)
                    .onSuccess { place ->
                        val state = place?.let { GpsResultState.Resolved(it) } ?: GpsResultState.NoPlace
                        latestAnswer = Answer(location.coordinates, generation, state)
                        emit(state)
                    }
                    .onFailure { emit(GpsResultState.Failure(it.cause)) }
            }
        }
    }

    private companion object {
        const val REUSE_DISTANCE_KM = 1.0
    }
}
