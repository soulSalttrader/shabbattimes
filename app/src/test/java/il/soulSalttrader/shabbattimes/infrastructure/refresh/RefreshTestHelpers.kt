package il.soulSalttrader.shabbattimes.infrastructure.refresh

import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.viewModel.Fixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

/** Subscribes to the screen state like the UI would. That also starts the halachic times pipeline. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.subscribeToState(f: Fixture) {
    backgroundScope.launch { f.vm.state.collect() }
    advanceUntilIdle()
}

internal fun List<UiEffect>.toasts(): List<UiEffect.ShowToast> = filterIsInstance<UiEffect.ShowToast>()
