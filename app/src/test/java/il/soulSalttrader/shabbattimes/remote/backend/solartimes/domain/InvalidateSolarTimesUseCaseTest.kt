package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.RecordingCacheControl
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class InvalidateSolarTimesUseCaseTest : FunSpec({
    context("invalidating") {
        test("should invalidate the cache once per call") {
            val control = RecordingCacheControl()
            val useCase = InvalidateSolarTimesUseCase(control)

            useCase()
            useCase()

            control.invalidations shouldBe 2
        }
    }
})
