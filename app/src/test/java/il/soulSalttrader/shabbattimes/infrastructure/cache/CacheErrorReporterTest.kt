package il.soulSalttrader.shabbattimes.infrastructure.cache

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.core.spec.style.FunSpec

class CacheErrorReporterTest : FunSpec({
    context("the default reporter") {
        test("should accept reports without failing") {
            shouldNotThrowAny { CacheErrorReporter.None.report("cache", "find", IllegalStateException("db down")) }
        }
    }
})
