package il.soulSalttrader.shabbattimes.infrastructure.location

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

class GpsConfigTest : FunSpec({
    context("debug build") {
        test("should request frequent high accuracy updates") {
            GpsConfig.forBuild(isDebug = true) shouldBe GpsConfig(GpsAccuracy.High, 1.seconds, 1000f)
        }
    }
    context("release build") {
        test("should request balanced updates") {
            GpsConfig.forBuild(isDebug = false) shouldBe GpsConfig(GpsAccuracy.Balanced, 30.seconds, 1000f)
        }
    }
})
