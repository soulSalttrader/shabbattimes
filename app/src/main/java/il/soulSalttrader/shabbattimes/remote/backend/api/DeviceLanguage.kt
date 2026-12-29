package il.soulSalttrader.shabbattimes.remote.backend.api

import java.util.Locale

internal fun deviceLanguage(): String? = Locale.getDefault().language
