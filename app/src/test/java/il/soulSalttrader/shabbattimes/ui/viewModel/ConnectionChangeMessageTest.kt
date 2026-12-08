package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.ui.UiText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ConnectionChangeMessageTest : FunSpec({
    context("connection getting worse") {
        test("should announce lost internet when the backend was reachable") {
            connectionChangeMessage(previous = Connected, current = NoInternet) shouldBe
                UiText.Resource(R.string.error_no_internet_connection)
        }

        test("should announce lost internet when the backend was already unreachable") {
            connectionChangeMessage(previous = BackendUnreachable, current = NoInternet) shouldBe
                UiText.Resource(R.string.error_no_internet_connection)
        }

        test("should announce an unreachable backend when the internet was fine") {
            connectionChangeMessage(previous = Connected, current = BackendUnreachable) shouldBe
                UiText.Resource(R.string.error_no_server_connection)
        }

        // Internet is back, but the backend is not: the actionable news is the backend.
        test("should announce an unreachable backend when internet comes back but the backend is down") {
            connectionChangeMessage(previous = NoInternet, current = BackendUnreachable) shouldBe
                UiText.Resource(R.string.error_no_server_connection)
        }
    }

    context("connection recovering") {
        test("should announce restored internet") {
            connectionChangeMessage(previous = NoInternet, current = Connected) shouldBe
                UiText.Resource(R.string.restored_internet_connection)
        }

        test("should announce a restored backend connection") {
            connectionChangeMessage(previous = BackendUnreachable, current = Connected) shouldBe
                UiText.Resource(R.string.restored_server_connection)
        }
    }

    context("nothing changed") {
        listOf(NoInternet, BackendUnreachable, Connected).forEach { status ->
            test("should stay silent when the status stays $status") {
                connectionChangeMessage(previous = status, current = status) shouldBe null
            }
        }
    }
})
