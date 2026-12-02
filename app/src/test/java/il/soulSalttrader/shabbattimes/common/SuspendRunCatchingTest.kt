package il.soulSalttrader.shabbattimes.common

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

class SuspendRunCatchingTest : FunSpec({
    class Boom : Error()

    test("should return the value on success") {
        suspendRunCatching { 42 }.getOrNull() shouldBe 42
    }

    test("should capture ordinary exceptions") {
        val e = IOException("x")
        suspendRunCatching { throw e }.exceptionOrNull() shouldBeSameInstanceAs e
    }

    test("should rethrow CancellationException") {
        shouldThrow<CancellationException> { suspendRunCatching { throw CancellationException("c") } }
    }

    test("should let withTimeout cancel the block") {
        shouldThrow<TimeoutCancellationException> { withTimeout(10.milliseconds) { suspendRunCatching { delay(1_000.milliseconds) } } }
    }

    test("should not capture Errors") {
        shouldThrow<Boom> { suspendRunCatching { throw Boom() } }
    }
})
