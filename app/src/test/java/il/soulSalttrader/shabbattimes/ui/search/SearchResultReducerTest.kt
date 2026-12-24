package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.ui.Input
import il.soulSalttrader.shabbattimes.ui.event.SearchEvent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SearchResultReducerTest : FunSpec({
    val loading = SearchUiState(
        query = Input.Value("jer "),
        suggestionResults = SearchResultState.Loading,
    )
    val found = listOf(jerusalemSuggestion(), jerusalemSuggestion(description = null))

    fun loaded(query: String, suggestions: List<LocationSuggestion>) =
        (SearchEvent.SuggestionsLoaded(query, suggestions).reducer reduce loading).suggestionResults

    context("results for the current query") {
        test("should carry the suggestions in order") {
            loaded("jer", found) shouldBe SearchResultState.Suggestions(found)
        }

        test("should report Empty without suggestions") {
            loaded("jer", emptyList()) shouldBe SearchResultState.Empty
        }
    }

    context("results for another query") {
        test("should ignore late suggestions") {
            loaded("je", found) shouldBe SearchResultState.Loading
        }

        test("should ignore a late failure") {
            SearchEvent.SuggestionsLoadFailed("je", null).reducer reduce loading shouldBe loading
        }
    }
})
