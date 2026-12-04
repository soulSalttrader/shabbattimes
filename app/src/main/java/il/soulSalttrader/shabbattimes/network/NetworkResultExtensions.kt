package il.soulSalttrader.shabbattimes.network

import il.soulSalttrader.shabbattimes.common.userMessage
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.viewModel.BatchOutcome

inline fun <T, R> NetworkResult<T>.fold(
    onSuccess: (T) -> R,
    onFailure: (NetworkResult.Failure) -> R,
): R =
    when (this) {
        is NetworkResult.Success -> onSuccess(data)
        is NetworkResult.Failure -> onFailure(this)
    }

inline fun <T, R> NetworkResult<T>.map(
    transform: (T) -> R,
): NetworkResult<R> =
    fold(
        onSuccess = { NetworkResult.Success(transform(it)) },
        onFailure = { it },
    )

inline fun <T> NetworkResult<T>.mapFailure(
    transform: (NetworkResult.Failure) -> NetworkResult.Failure,
): NetworkResult<T> =
    when (this) {
        is NetworkResult.Success -> this
        is NetworkResult.Failure -> transform(this)
    }

inline fun <T> NetworkResult<T>.onSuccess(action: (T) -> Unit): NetworkResult<T> {
    if (this is NetworkResult.Success) {
        action(data)
    }

    return this
}

inline fun <T> NetworkResult<T>.onFailure(action: (NetworkResult.Failure) -> Unit): NetworkResult<T> {
    if (this is NetworkResult.Failure) {
        action(this)
    }
    return this
}

fun <T> NetworkResult<T>.getOrThrow(): T = when (this) {
    is NetworkResult.Success -> data
    is NetworkResult.Failure -> throw cause ?: IllegalStateException("NetworkResult.Failure without a cause")
}

inline fun <T> NetworkResult<T>.getOrElse(onFailure: (NetworkResult.Failure) -> Nothing): T =
    when (this) {
        is NetworkResult.Success -> data
        is NetworkResult.Failure -> onFailure(this)
    }

fun <T> List<NetworkResult<T>>.toBatchOutcome(
    messageOf: (Throwable?) -> UiText = { it.userMessage() },
): BatchOutcome {
    val failures = filterIsInstance<NetworkResult.Failure>()
    return when {
        failures.isEmpty() -> BatchOutcome.AllSucceeded
        failures.size == size -> BatchOutcome.AllFailed(messageOf(failures.first().cause))
        else -> {
            BatchOutcome.PartiallyFailed(
                failedCount = failures.size,
                totalCount = size,
                sampleMessage = messageOf(failures.first().cause),
            )
        }
    }
}
