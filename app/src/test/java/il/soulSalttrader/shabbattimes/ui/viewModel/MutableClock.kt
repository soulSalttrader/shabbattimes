package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.infrastructure.cache.T0
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class MutableClock(private var current: Instant = T0) : Clock {
    override fun now(): Instant = current

    fun advance(duration: Duration) {
        current += duration
    }

    fun set(instant: Instant) {
        current = instant
    }
}
