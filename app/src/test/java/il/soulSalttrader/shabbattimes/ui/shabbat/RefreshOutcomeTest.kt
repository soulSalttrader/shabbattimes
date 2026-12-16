package il.soulSalttrader.shabbattimes.ui.shabbat

import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.core.domain.halachicTimes
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import il.soulSalttrader.shabbattimes.ui.UiText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class RefreshOutcomeTest : FunSpec({
    val stale = halachicTimes(freshness = Freshness.Stale(IllegalStateException("offline")))
    val fresh = halachicTimes(freshness = Freshness.Fresh)

    context("summarizing a refresh") {
        test("should be refreshed when nothing is stale") {
            listOf(fresh, fresh).toRefreshOutcome() shouldBe RefreshOutcome.Refreshed
        }

        test("should be refreshed when there are no locations") {
            emptyList<HalachicTimes>().toRefreshOutcome() shouldBe RefreshOutcome.Refreshed
        }

        test("should show saved times when everything is stale") {
            listOf(stale, stale).toRefreshOutcome() shouldBe RefreshOutcome.ShowingSavedTimes
        }

        test("should count the stale locations when only some are stale") {
            listOf(stale, fresh, fresh).toRefreshOutcome() shouldBe RefreshOutcome.PartiallySaved(1, 3)
        }
    }

    context("messages") {
        test("should say nothing for a successful refresh") {
            RefreshOutcome.Refreshed.toMessage().shouldBeNull()
        }

        test("should explain that saved times are shown") {
            RefreshOutcome.ShowingSavedTimes.toMessage() shouldBe UiText.Resource(R.string.refresh_failed_showing_saved)
        }

        test("should say how many locations could not be refreshed") {
            RefreshOutcome.PartiallySaved(1, 3).toMessage() shouldBe
                UiText.Resource(R.string.refresh_failed_partial, listOf(1, 3))
        }
    }
})
