package il.soulSalttrader.shabbattimes.infrastructure.location

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class GpsConfig(
    val accuracy: GpsAccuracy,
    val interval: Duration,
    val minDistanceMeters: Float,
) {
    companion object {
        fun forBuild(isDebug: Boolean) = GpsConfig(
            accuracy = if (isDebug) GpsAccuracy.High else GpsAccuracy.Balanced,
            interval = if (isDebug) 1.seconds else 30.seconds,
            minDistanceMeters = 1000f,
        )
    }
}
