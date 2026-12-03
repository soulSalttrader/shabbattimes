package il.soulSalttrader.shabbattimes.common

import il.soulSalttrader.shabbattimes.network.NetworkResult

fun Throwable.asNetworkFailure(): NetworkResult.Failure = NetworkResult.Failure(cause = this)
