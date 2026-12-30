package il.soulSalttrader.shabbattimes.core.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

sealed interface TimeState {
    data class Available(val instant: Instant, val zone: ZoneId) : TimeState {
        val time: LocalTime = instant.atZone(zone).toLocalTime()
        val date: LocalDate = instant.atZone(zone).toLocalDate()
    }

    data class Unavailable(val reason: Any? = null) : TimeState
}
