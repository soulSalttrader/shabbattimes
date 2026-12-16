package il.soulSalttrader.shabbattimes.ui.shabbat

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.CALL_TIMEOUT_SECONDS
import kotlin.time.Duration.Companion.seconds

/**
 * Safety net for the spinner: it ends here even if no load ever finishes.
 * Must stay above the backend call timeout ([CALL_TIMEOUT_SECONDS] 30 s).
 */
internal val REFRESH_GUARD = CALL_TIMEOUT_SECONDS.seconds + REFRESH_GUARD_BUFFER_SECONDS.seconds
internal const val REFRESH_GUARD_BUFFER_SECONDS = 15L
