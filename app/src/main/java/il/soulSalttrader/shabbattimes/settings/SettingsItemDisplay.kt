package il.soulSalttrader.shabbattimes.settings

data class SettingsItemDisplay(
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null,
)
