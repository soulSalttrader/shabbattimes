package il.soulSalttrader.shabbattimes.core.ui

import androidx.compose.runtime.Immutable

@Immutable
data class RefreshConfig(
    val isRefreshing: Boolean,
    val onRefresh: () -> Unit,
)
