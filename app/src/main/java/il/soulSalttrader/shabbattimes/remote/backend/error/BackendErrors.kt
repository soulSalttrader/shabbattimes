package il.soulSalttrader.shabbattimes.remote.backend.error

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.network.backendCall

internal suspend fun <T> backendResult(block: suspend () -> T): NetworkResult<T> =
    try {
        NetworkResult.Success(backendCall(block))
    } catch (e: BackendException) {
        NetworkResult.Failure(e) // cancellation passes through backendCall untouched
    }
