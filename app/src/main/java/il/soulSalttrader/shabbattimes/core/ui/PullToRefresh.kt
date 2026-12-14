package il.soulSalttrader.shabbattimes.core.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Pull-to-refresh around [content].
 * Stateless: the caller owns [isRefreshing] and decides what [onRefresh] does.
 *
 * [content] must contain a scrollable (a LazyColumn, for example), because the gesture starts from a nested scroll.
 * Anything that should not react to the pull, such as overlays, belongs outside this slot.
 *
 * The one place to change the indicator for the whole app.
 */
@Composable
fun PullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        content = content,
    )
}
