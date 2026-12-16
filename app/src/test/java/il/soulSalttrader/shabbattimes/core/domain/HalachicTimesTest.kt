package il.soulSalttrader.shabbattimes.core.domain

import il.soulSalttrader.shabbattimes.model.toDisplay
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class HalachicTimesTest : FunSpec({
    context("display") {
        test("should ignore the freshness") {
            val stale = halachicTimes(freshness = Freshness.Stale(IllegalStateException("offline")))

            stale.toDisplay() shouldBe halachicTimes(freshness = Freshness.Fresh).toDisplay()
        }
    }
})
