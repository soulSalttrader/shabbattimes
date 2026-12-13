package il.soulSalttrader.shabbattimes.core.di

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Clock

class ClockModuleTest : FunSpec({
    context("providing the clock") {
        test("should provide the system clock") {
            ClockModule.provideClock() shouldBe Clock.System
        }
    }
})
