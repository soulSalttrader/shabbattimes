package il.soulSalttrader.shabbattimes.network

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.types.shouldBeSameInstanceAs
import java.io.IOException

class NetworkResultGetOrThrowTest : FunSpec({
    test("should throw the original cause, not a wrapper") {
        val cause = IOException("offline")
        shouldThrow<IOException> { NetworkResult.Failure(cause).getOrThrow() } shouldBeSameInstanceAs cause
    }

    test("should throw IllegalStateException when the failure has no cause") {
        shouldThrow<IllegalStateException> { NetworkResult.Failure().getOrThrow() }
    }
})
