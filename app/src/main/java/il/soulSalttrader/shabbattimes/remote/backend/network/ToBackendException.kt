package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal fun Throwable.toBackendException(json: Json = JsonConfig.json): BackendException = when (this) {
    is BackendException       -> this
    is HttpException          -> toBackendExceptionByStatus(json)
    is InterruptedIOException -> BackendException.Timeout(this)
    is SerializationException -> BackendException.InvalidResponse(this)
    is IOException            -> BackendException.Network(this)
    else                      -> BackendException.Unexpected(this)
}
