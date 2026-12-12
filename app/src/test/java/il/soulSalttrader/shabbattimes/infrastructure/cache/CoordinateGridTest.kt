package il.soulSalttrader.shabbattimes.infrastructure.cache

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class CoordinateGridTest : FunSpec({
    context("snapping to the grid") {
        gridVectors.forEach { v ->
            test("should snap ${v.latitude}, ${v.longitude} at ${v.decimals} decimals to ${v.centerLatitude}, ${v.centerLongitude}") {
                CoordinateGrid(v.decimals).cellOf(v.latitude, v.longitude) shouldBe v.expectedCell()
            }
        }
    }

    context("cell centers") {
        gridVectors.forEach { v ->
            test("should map the center of ${v.latitude}, ${v.longitude} at ${v.decimals} decimals back to the same cell") {
                val grid = CoordinateGrid(v.decimals)
                val cell = grid.cellOf(v.latitude, v.longitude)

                grid.cellOf(cell.centerLatitude, cell.centerLongitude) shouldBe cell
            }
        }
    }

    context("points around a cell") {
        test("should share a cell when points differ below the precision") {
            val grid = CoordinateGrid(3)

            grid.cellOf(49.1951, 16.6068) shouldBe grid.cellOf(49.1949, 16.6071)
        }

        test("should use another cell when points differ at the precision") {
            val grid = CoordinateGrid(3)

            grid.cellOf(49.1951, 16.6068) shouldNotBe grid.cellOf(49.1961, 16.6068)
        }
    }

    context("key part") {
        test("should differ between cells") {
            val grid = CoordinateGrid(3)

            grid.cellOf(49.1951, 16.6068).keyPart shouldNotBe grid.cellOf(31.7683, 35.2137).keyPart
        }

        test("should differ between precisions even when the units are equal") {
            // both are (1, 1) units, but 0.1° and 0.01° are different places
            CoordinateGrid(1).cellOf(0.1, 0.1).keyPart shouldNotBe CoordinateGrid(2).cellOf(0.01, 0.01).keyPart
        }
    }

    context("construction") {
        CoordinateGrid.DECIMALS_RANGE.forEach { valid ->
            test("should accept $valid decimals") {
                CoordinateGrid(valid).decimals shouldBe valid
            }
        }

        listOf(-1, 6).forEach { invalid ->
            test("should reject $invalid decimals") {
                shouldThrow<IllegalArgumentException> { CoordinateGrid(invalid) }
            }
        }
    }

    context("invalid input") {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { invalid ->
            test("should reject a latitude of $invalid") {
                shouldThrow<IllegalArgumentException> { CoordinateGrid(3).cellOf(invalid, 0.0) }
            }

            test("should reject a longitude of $invalid") {
                shouldThrow<IllegalArgumentException> { CoordinateGrid(3).cellOf(0.0, invalid) }
            }
        }
    }
})
