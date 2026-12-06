package il.soulSalttrader.shabbattimes.network.observer

import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class HasValidatedInternetSpec : FunSpec({
    context("hasValidatedInternet") {
        test("should be false when there are no capabilities") {
            val capabilities: NetworkCapabilities? = null

            capabilities.hasValidatedInternet() shouldBe false
        }

        listOf(
            Case(internet = true, validated = true, expected = true),
            Case(internet = true, validated = false, expected = false),
            Case(internet = false, validated = true, expected = false),
            Case(internet = false, validated = false, expected = false),
        ).forEach { (internet, validated, expected) ->
            test("should be $expected when internet=$internet and validated=$validated") {
                val capabilities = mockk<NetworkCapabilities> {
                    every { hasCapability(NET_CAPABILITY_INTERNET) } returns internet
                    every { hasCapability(NET_CAPABILITY_VALIDATED) } returns validated
                }

                capabilities.hasValidatedInternet() shouldBe expected
            }
        }
    }
})

private data class Case(val internet: Boolean, val validated: Boolean, val expected: Boolean)
