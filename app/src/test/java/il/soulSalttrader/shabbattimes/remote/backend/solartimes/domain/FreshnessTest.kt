package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class FreshnessTest : FunSpec({
    val firstCause = IllegalStateException("first")
    val secondCause = IllegalStateException("second")

    context("combining two values") {
        test("should be fresh when both are fresh") {
            worstOf(Freshness.Fresh, Freshness.Fresh) shouldBe Freshness.Fresh
        }

        test("should be stale when only the first is stale") {
            worstOf(Freshness.Stale(firstCause), Freshness.Fresh) shouldBe Freshness.Stale(firstCause)
        }

        test("should be stale when only the second is stale") {
            worstOf(Freshness.Fresh, Freshness.Stale(secondCause)) shouldBe Freshness.Stale(secondCause)
        }

        test("should keep the first cause when both are stale") {
            worstOf(Freshness.Stale(firstCause), Freshness.Stale(secondCause)) shouldBe Freshness.Stale(firstCause)
        }
    }
})
