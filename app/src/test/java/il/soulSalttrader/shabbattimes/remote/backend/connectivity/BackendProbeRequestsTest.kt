package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class BackendProbeRequestsTest : FunSpec({
    context("delivering a request") {
        test("should wake a consumer that is already waiting") {
            runTest {
                val requests = BackendProbeRequests()
                val delivered = async { requests.awaitRequest() }
                runCurrent()
                delivered.isCompleted shouldBe false

                requests.requestProbe()
                runCurrent()

                delivered.isCompleted shouldBe true
            }
        }

        test("should keep a request that arrives before anyone waits") {
            runTest {
                val requests = BackendProbeRequests()

                requests.requestProbe()

                withTimeoutOrNull(1.seconds) { requests.awaitRequest() } shouldBe Unit
            }
        }
    }

    context("many requests") {
        test("should collapse a burst into a single request") {
            runTest {
                val requests = BackendProbeRequests()

                repeat(10) { requests.requestProbe() }

                withTimeoutOrNull(1.seconds) { requests.awaitRequest() } shouldBe Unit
                withTimeoutOrNull(1.seconds) { requests.awaitRequest() } shouldBe null
            }
        }
    }

    context("discarding") {
        test("should forget a pending request") {
            runTest {
                val requests = BackendProbeRequests()
                requests.requestProbe()

                requests.discardPending()

                withTimeoutOrNull(1.seconds) { requests.awaitRequest() } shouldBe null
            }
        }

        test("should not affect requests made afterwards") {
            runTest {
                val requests = BackendProbeRequests()
                requests.requestProbe()
                requests.discardPending()

                requests.requestProbe()

                withTimeoutOrNull(1.seconds) { requests.awaitRequest() } shouldBe Unit
            }
        }
    }
})
