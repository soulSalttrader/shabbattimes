package il.soulSalttrader.shabbattimes.network.observer

import android.net.ConnectivityManager
import android.net.ConnectivityManager.NetworkCallback
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Emits whether the network the system routes our traffic over (the *default* network)
 * currently has validated internet access.
 *
 * Relies on the documented contract of [ConnectivityManager.registerDefaultNetworkCallback]:
 *  - `onLost` is delivered only for the last network reported by `onAvailable`, and only when no
 *    other network replaced it, so it really means "no default network".
 *  - From API 26, `onAvailable` is immediately followed by `onCapabilitiesChanged`, which is why
 *    `onAvailable` is not overridden and no synchronous ConnectivityManager getters are used in callbacks.
 *  - `onUnavailable` is only delivered for `requestNetwork(...)`, never here.
 *
 * Requires minSdk >= 26 (the `onCapabilitiesChanged` ordering guarantee above).
 */
internal fun ConnectivityManager.internetAccessFlow(): Flow<Boolean> = callbackFlow {
    // The callback stays silent when there is no default network at all, so seed that case.
    // Seeding *before* registering means a fresher callback value can never be overwritten by a stale seed.
    trySend(getNetworkCapabilities(activeNetwork).hasValidatedInternet())

    val callback = object : NetworkCallback() {
        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            trySend(networkCapabilities.hasValidatedInternet())
        }

        override fun onLost(network: Network) {
            trySend(false)
        }
    }

    registerDefaultNetworkCallback(callback)
    awaitClose { unregisterNetworkCallback(callback) }
}.conflate() // only the latest state matters; guarantees trySend never drops the newest value
