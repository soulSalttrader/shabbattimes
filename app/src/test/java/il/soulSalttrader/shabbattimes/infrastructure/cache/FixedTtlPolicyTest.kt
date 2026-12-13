package il.soulSalttrader.shabbattimes.infrastructure.cache

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class FixedTtlPolicyTest : FunSpec({
    context("time to live") {
        test("should return the configured duration for every key") {
            val policy = FixedTtlPolicy(6.hours)

            policy.timeToLiveFor(testKey("a")) shouldBe 6.hours
            policy.timeToLiveFor(testKey("b")) shouldBe 6.hours
        }
    }

    context("construction") {
        listOf(Duration.ZERO, (-1).hours, Duration.INFINITE).forEach { invalid ->
            test("should reject $invalid") {
                shouldThrow<IllegalArgumentException> { FixedTtlPolicy(invalid) }
            }
        }
    }
})
