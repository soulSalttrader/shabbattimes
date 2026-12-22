package il.soulSalttrader.shabbattimes.remote.backend.api

/**
 * The `lang` value for the geocoding endpoints, from the device's language subtag
 * (`Locale.getDefault().language`).
 * Always returns a code the backend accepts, falling back to [BACKEND_FALLBACK_LANGUAGE].
 */
internal fun backendLanguageFor(deviceLanguage: String?): String {
    val code = deviceLanguage.orEmpty().trim()
        .substringBefore('-').substringBefore('_')
        .lowercase()
    val current = RENAMED_LANGUAGES[code] ?: code
    val isTwoLetters = current.length == 2 && current.all { it in 'a'..'z' }

    return if (isTwoLetters && current !in UNSUPPORTED_BY_BACKEND) current else BACKEND_FALLBACK_LANGUAGE
}

internal const val BACKEND_FALLBACK_LANGUAGE = "en"

// The JDK's former language codes. The backend rejects them.
private val RENAMED_LANGUAGES = mapOf("iw" to "he", "in" to "id", "ji" to "yi", "mo" to "ro")

// Valid ISO 639-1 codes that the geocoding provider does not support.
private val UNSUPPORTED_BY_BACKEND = setOf("dz", "zu")
