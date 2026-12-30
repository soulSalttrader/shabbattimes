package il.soulSalttrader.shabbattimes.data

import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationEntity

internal fun savedEntity(
    id: String,
    sortOrder: Int = 0,
    name: String = id,
) = SavedLocationEntity(
    id = id,
    name = name,
    latitude = 32.3214,
    longitude = 34.8531,
    timeZoneId = "Asia/Jerusalem",
    sortOrder = sortOrder,
)
