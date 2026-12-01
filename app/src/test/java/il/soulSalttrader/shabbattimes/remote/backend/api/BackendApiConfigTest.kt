package il.soulSalttrader.shabbattimes.remote.backend.api

import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.from
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class BackendApiConfigTest : FunSpec({
    test("should append a trailing slash") {
        from("https://api.example.com/base", false).baseUrl.toString() shouldBe "https://api.example.com/base/"
    }

    test("should keep an existing trailing slash") {
        from("http://localhost:8080/", true).baseUrl.toString() shouldBe "http://localhost:8080/"
    }

    test("should reject a blank url") {
        shouldThrow<IllegalArgumentException> { from("", true) }
    }

    test("should reject cleartext when it is not allowed") {
        shouldThrow<IllegalArgumentException> { from("http://api.example.com/", false) }
    }

    test("should accept https when cleartext is not allowed") {
        from("https://api.example.com/", false).baseUrl.isHttps shouldBe true
    }

    test("should reject garbage") {
        shouldThrow<IllegalArgumentException> { from("not a url", true) }
    }
})
