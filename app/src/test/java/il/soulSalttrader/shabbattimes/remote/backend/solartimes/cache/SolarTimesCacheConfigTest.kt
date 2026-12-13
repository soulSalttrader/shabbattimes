package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CoordinateGrid
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SolarTimesCacheConfigTest : FunSpec({
    context("key precision") {
        CoordinateGrid.DECIMALS_RANGE.forEach { valid ->
            test("should accept $valid decimals") {
                SolarTimesCacheConfig(keyPrecisionDecimals = valid).keyPrecisionDecimals shouldBe valid
            }
        }

        listOf(-1, 6).forEach { invalid ->
            test("should reject $invalid decimals") {
                shouldThrow<IllegalArgumentException> { SolarTimesCacheConfig(keyPrecisionDecimals = invalid) }
            }
        }
    }

    context("defaults") {
        test("should have a default precision the grid accepts") {
            CoordinateGrid(SolarTimesCacheConfig().keyPrecisionDecimals).decimals shouldBe
                SolarTimesCacheConfig.DEFAULT_KEY_PRECISION_DECIMALS
        }
    }
})
