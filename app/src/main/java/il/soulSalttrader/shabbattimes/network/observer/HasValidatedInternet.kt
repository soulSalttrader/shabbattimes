package il.soulSalttrader.shabbattimes.network.observer

import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED

fun NetworkCapabilities?.hasValidatedInternet(): Boolean {
    return this != null && hasCapability(NET_CAPABILITY_INTERNET) && hasCapability(NET_CAPABILITY_VALIDATED)
}
