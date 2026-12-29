package il.soulSalttrader.shabbattimes.useCase

import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * User-initiated requests for a fresh reverse lookup.
 * Each request starts a new generation.
 * */
@Singleton
class GpsRefreshRequests @Inject constructor() {
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation.asStateFlow()

    fun request() = _generation.update { it + 1 }
}
