package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.network.onFailure
import il.soulSalttrader.shabbattimes.network.onSuccess
import il.soulSalttrader.shabbattimes.repository.ReverseRepository
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class ResolveGpsLocationUseCase @Inject constructor(
    private val reverseRepository: ReverseRepository,
    private val observeGpsLocation: ObserveGpsLocationUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<GpsResultState> = observeGpsLocation()
        .flatMapLatest { state ->
            when (state) {
                is CurrentLocationState.Idle -> flowOf(GpsResultState.Idle)
                is CurrentLocationState.Fetching -> flowOf(GpsResultState.Loading)
                is CurrentLocationState.Available -> flow {
                    emit(GpsResultState.Loading)
                    reverseRepository.reverse(state.coordinates)
                        .onSuccess { location ->
                            emit(location?.let { GpsResultState.Resolved(it) } ?: GpsResultState.Failure(null))
                        }
                        .onFailure { emit(GpsResultState.Failure(it.cause)) }
                }
            }
        }
}
