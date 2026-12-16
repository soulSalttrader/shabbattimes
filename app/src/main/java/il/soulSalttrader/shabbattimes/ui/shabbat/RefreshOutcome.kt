package il.soulSalttrader.shabbattimes.ui.shabbat

import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import il.soulSalttrader.shabbattimes.ui.UiText

internal sealed interface RefreshOutcome {
    data object Refreshed : RefreshOutcome
    data object ShowingSavedTimes : RefreshOutcome
    data class PartiallySaved(val staleCount: Int, val totalCount: Int) : RefreshOutcome
}

internal fun List<HalachicTimes>.toRefreshOutcome(): RefreshOutcome {
    val stale = count { it.freshness is Freshness.Stale }
    return when (stale) {
        0    -> RefreshOutcome.Refreshed
        size -> RefreshOutcome.ShowingSavedTimes
        else -> RefreshOutcome.PartiallySaved(stale, size)
    }
}

internal fun RefreshOutcome.toMessage(): UiText? = when (this) {
    is RefreshOutcome.Refreshed -> null
    is RefreshOutcome.ShowingSavedTimes -> UiText.Resource(R.string.refresh_failed_showing_saved)
    is RefreshOutcome.PartiallySaved -> UiText.Resource(R.string.refresh_failed_partial, listOf(staleCount, totalCount))
}
