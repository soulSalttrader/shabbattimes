package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.annotation.StringRes
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import io.mockk.mockk

internal fun networkError(): Throwable = mockk<BackendException.Network>(relaxed = true)

internal fun FakeSolarTimesRepository.failLoadsWith(error: Throwable) {
    result = NetworkResult.Failure(error)
}

internal fun failureToast(@StringRes message: Int): UiEffect = UiEffect.ShowToast(UiText.Resource(message))

/** A throwable the use case doesn't map to a NetworkResult.Failure, so it escapes into the ViewModel's flow. */
internal fun unexpectedError(): Throwable = IllegalStateException("unexpected")
