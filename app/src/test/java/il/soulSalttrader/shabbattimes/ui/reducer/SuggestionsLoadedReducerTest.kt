package il.soulSalttrader.shabbattimes.ui.reducer

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.ui.Input
import il.soulSalttrader.shabbattimes.ui.event.SearchEvent
import il.soulSalttrader.shabbattimes.ui.normalizedOrEmpty
import il.soulSalttrader.shabbattimes.ui.search.SearchResultState
import il.soulSalttrader.shabbattimes.ui.search.SearchUiState
import il.soulSalttrader.shabbattimes.ui.search.jerusalemSuggestion
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SuggestionsLoadedReducerTest : FunSpec({
    val withoutAddress = jerusalemSuggestion().copy(description = null)

    fun reduce(query: Input<String>, suggestions: List<LocationSuggestion>) =
        SearchEvent.SuggestionsLoaded(query.normalizedOrEmpty(), suggestions).reducer reduce SearchUiState(query = query)

    context("suggestions loaded") {
        test("should report no results for a query without suggestions") {
            reduce(Input.Value("zzz"), emptyList()).suggestionResults shouldBe SearchResultState.Empty
        }

        test("should carry the suggestions with their descriptions, in order") {
            reduce(Input.Value("jer"), listOf(jerusalemSuggestion(), withoutAddress)).suggestionResults shouldBe
                SearchResultState.Suggestions(listOf(jerusalemSuggestion(), withoutAddress))
        }
    }
})
