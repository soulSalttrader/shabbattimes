package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHealthApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendRetrofitReachabilityCheckerTest : FunSpec({
    context("backend answers") {
        test("should be reachable when the backend answers with a 2xx status") {
            checkerTest { f ->
                coEvery { f.api.alive() } returns Response.success(Unit)

                f.checker.isReachable() shouldBe true
            }
        }

        listOf(404, 500, 502, 503).forEach { status ->
            test("should be unreachable when the backend answers with status $status") {
                checkerTest { f ->
                    coEvery { f.api.alive() } returns errorResponse(status)

                    f.checker.isReachable() shouldBe false
                }
            }
        }
    }

    context("backend does not answer") {
        listOf(IOException(), SocketTimeoutException(), UnknownHostException(), IllegalStateException())
            .forEach { failure ->
                test("should be unreachable when the call fails with ${failure::class.simpleName}") {
                    checkerTest { f ->
                        coEvery { f.api.alive() } throws failure

                        f.checker.isReachable() shouldBe false
                    }
                }
            }

        test("should be unreachable once the timeout has elapsed, and not before") {
            checkerTest { f ->
                coEvery { f.api.alive() } coAnswers { awaitCancellation() }

                f.checker.isReachable() shouldBe false

                currentTime shouldBe BackendRetrofitReachabilityChecker.TIMEOUT.inWholeMilliseconds
            }
        }
    }

    context("cancellation") {
        // If cancellation were swallowed into `false`, `result` would be set instead of staying null.
        test("should propagate cancellation instead of reporting the backend as unreachable") {
            checkerTest { f ->
                coEvery { f.api.alive() } coAnswers { awaitCancellation() }
                var result: Boolean? = null

                val caller = launch { result = f.checker.isReachable() }
                runCurrent()
                caller.cancelAndJoin()

                result shouldBe null
            }
        }
    }
})

private class RetrofitReachabilityFixture {
    val api = mockk<BackendHealthApi>()
    val checker = BackendRetrofitReachabilityChecker(api)
}

private fun checkerTest(block: suspend TestScope.(RetrofitReachabilityFixture) -> Unit) = runTest {
    this.block(RetrofitReachabilityFixture())
}

private fun errorResponse(status: Int): Response<Unit> =
    Response.error(status, "".toResponseBody(null))
