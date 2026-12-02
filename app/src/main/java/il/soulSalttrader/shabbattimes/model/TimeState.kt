package il.soulSalttrader.shabbattimes.model

import java.time.LocalDate
import java.time.LocalTime

sealed interface TimeState {
    data class Available(val time: LocalTime, val date: LocalDate) : TimeState
    data class Unavailable(val reason: Any? = null) : TimeState
}
