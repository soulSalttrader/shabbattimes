package il.soulSalttrader.shabbattimes.common

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList

class PairwiseTest : FunSpec({
    context("too few values") {
        test("should emit nothing for an empty flow") {
            emptyFlow<Int>().pairwise().toList().shouldBeEmpty()
        }

        test("should emit nothing for a single value") {
            flowOf(1).pairwise().toList().shouldBeEmpty()
        }
    }

    context("pairing") {
        test("should pair every value with its predecessor") {
            flowOf(1, 2, 3).pairwise().toList() shouldContainExactly listOf(1 to 2, 2 to 3)
        }

        test("should keep repeated values") {
            flowOf(1, 1, 2).pairwise().toList() shouldContainExactly listOf(1 to 1, 1 to 2)
        }

        test("should treat a null first value as a real predecessor") {
            flowOf<Int?>(null, 1).pairwise().toList() shouldContainExactly listOf(null to 1)
        }
    }
})
