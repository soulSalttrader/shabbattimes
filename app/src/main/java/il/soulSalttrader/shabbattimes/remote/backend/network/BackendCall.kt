package il.soulSalttrader.shabbattimes.remote.backend.network

import kotlin.coroutines.cancellation.CancellationException

internal suspend fun <T> backendCall(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw e.toBackendException()
    }
