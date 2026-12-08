package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import kotlinx.coroutines.flow.Flow

interface BackendConnectionObserver {
    val status: Flow<BackendConnectionStatus>
}
