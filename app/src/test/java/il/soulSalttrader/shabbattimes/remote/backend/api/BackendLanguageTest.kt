package il.soulSalttrader.shabbattimes.remote.backend.api

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.util.*

class BackendLanguageTest : FunSpec({
    context("legacy codes the backend rejects") {
        mapOf("iw" to "he", "in" to "id", "ji" to "yi", "mo" to "ro").forEach { (legacy, current) ->
            test("should rename $legacy to $current") { backendLanguageFor(legacy) shouldBe current }
        }
    }

    context("supported codes") {
        listOf("en", "he", "ru", "fr", "zh", "ar").forEach { code ->
            test("should keep $code") { backendLanguageFor(code) shouldBe code }
        }
    }

    context("codes the provider does not support") {
        listOf("dz", "zu").forEach { code ->
            test("should fall back for $code") { backendLanguageFor(code) shouldBe "en" }
        }
    }

    context("input that is not a two-letter code") {
        listOf(null, "", "   ", "e", "eng", "fil", "e1", "--", "ע").forEach { raw ->
            test("should fall back for '$raw'") { backendLanguageFor(raw) shouldBe "en" }
        }
    }

    context("tolerated spelling") {
        mapOf(
            "HE" to "he", " en " to "en", "he-IL" to "he", "he_IL" to "he",
            "IW" to "he", "zh-Hans" to "zh", "iw-IL" to "he",
        ).forEach { (raw, expected) ->
            test("should read '$raw' as $expected") { backendLanguageFor(raw) shouldBe expected }
        }
    }

    test("should not depend on the default locale") {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR")) // "I".lowercase() is "ı" in Turkish
            backendLanguageFor("IN") shouldBe "id"
        } finally {
            Locale.setDefault(previous)
        }
    }

    context("against every ISO 639-1 code the JDK knows") {
        // Mirrors the backend's GeocodingLanguages.SUPPORTED. Update here if it changes there.
        val supported = Locale.getISOLanguages().toSet() - setOf("dz", "zu", "in", "iw", "ji", "mo")

        test("should keep every supported code unchanged") {
            supported.filter { backendLanguageFor(it) != it } shouldBe emptyList()
        }
        test("should never produce a code the backend would reject") {
            Locale.getISOLanguages().map(::backendLanguageFor).filter { it !in supported } shouldBe emptyList()
        }
    }
})
