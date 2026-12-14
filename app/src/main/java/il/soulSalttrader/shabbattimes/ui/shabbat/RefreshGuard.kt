package il.soulSalttrader.shabbattimes.ui.shabbat

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Safety net for the spinner: it ends here even if no load ever finishes.
 * Must stay above the backend call timeout (30 s).
 */
internal val REFRESH_GUARD: Duration = 45.seconds
