package il.soulSalttrader.shabbattimes.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.TestTags
import il.soulSalttrader.shabbattimes.common.userMessage
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.ui.UiText.Resource
import il.soulSalttrader.shabbattimes.ui.attribution.AttributionLine
import il.soulSalttrader.shabbattimes.ui.attribution.DataAttributions

@Composable
fun ColumnScope.LocationSearchSuggestionPanel(
    query: String,
    expanded: Boolean,
    results: SearchResultState,
    onSuggestionSelected: (ResolvedLocation) -> Unit,

    modifier: Modifier = Modifier,

    visibilityModifier: Modifier = Modifier,

    containerModifier: Modifier = Modifier,
    containerShape: Shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
    containerTonalElevation: Dp = 4.dp,
    containerMaxHeight: Dp = 320.dp,

    listModifier: Modifier = Modifier,
    itemsContent: LazyListScope.() -> Unit = {},
) {
    val errorMessage = (results as? SearchResultState.Failure)?.let { it.cause.userMessage().asString() }
    val noResultsHint = Resource(R.string.search_no_results,listOf(query.trim())).asString()

    AnimatedVisibility(
        modifier = modifier.then(visibilityModifier),
        visible = expanded,
    ) {
        Surface(
            modifier = containerModifier
                .fillMaxWidth()
                .heightIn(max = containerMaxHeight),
            shape = containerShape,
            tonalElevation = containerTonalElevation,
        ) {
            LazyColumn(
                modifier = listModifier.fillMaxWidth(),
            ) {
                itemsContent()

                when (results) {
                    is SearchResultState.Idle -> Unit
                    is SearchResultState.Loading -> loadingIndicator()
                    is SearchResultState.Empty -> suggestionHint(hint = noResultsHint)
                    is SearchResultState.Suggestions -> suggestionList(results.suggestions, onSuggestionSelected)
                    is SearchResultState.Failure -> errorMessage?.let { suggestionHint(hint = it) }
                }
            }
        }
    }
}

private fun LazyListScope.suggestionList(
    suggestions: List<LocationSuggestion>,
    onSuggestionSelected: (ResolvedLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    itemsIndexed(
        items = suggestions,
        key = { index, _ -> index },
    ) { index, suggestion ->
        SuggestionListItem(
            suggestion = suggestion,
            modifier = modifier,
            onSuggestionSelected = onSuggestionSelected,
        )

        if (index < suggestions.lastIndex) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }

    if (suggestions.isNotEmpty()) {
        item(key = "attribution") {
            AttributionLine(
                attributions = DataAttributions.geocoding,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun SuggestionListItem(
    suggestion: LocationSuggestion,
    modifier: Modifier,
    onSuggestionSelected: (ResolvedLocation) -> Unit,
) {
    ListItem(
        content = { Text(suggestion.location.name) },
        supportingContent = suggestion.description?.let { description -> { Text(description) } },
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSuggestionSelected(suggestion.location) }
            .testTag(TestTags.SEARCH_SUGGESTION_ITEM),
    )
}

private fun LazyListScope.suggestionHint(
    modifier: Modifier = Modifier,
    hint: String,
) {
    item {
        Text(text = hint, modifier = modifier.padding(16.dp))
    }
}

private fun LazyListScope.loadingIndicator() {
    item {
        Box(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
    }
}
