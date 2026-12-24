package il.soulSalttrader.shabbattimes.ui.reducer

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.ui.Input
import il.soulSalttrader.shabbattimes.ui.event.SearchEvent
import il.soulSalttrader.shabbattimes.ui.search.SearchResultState
import il.soulSalttrader.shabbattimes.ui.search.SearchUiState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.ZoneId

class SuggestionsLoadedReducerTest : FunSpec({
    val jerusalem = LocationSuggestion(
        location = ResolvedLocation(
            id = "il:31.7788:35.2258",
            name = "Jerusalem",
            coordinates = Coordinates(31.7788, 35.2258),
            timeZoneId = ZoneId.of("Asia/Jerusalem"),
        ),
        description = "ירושלים, Jerusalem, Jerusalem District, Israel",
    )
    val withoutAddress = jerusalem.copy(description = null)

    fun reduce(query: Input<String>, suggestions: List<LocationSuggestion>) =
        SearchEvent.SuggestionsLoaded(suggestions).reducer reduce SearchUiState(query = query)

    context("suggestions loaded") {
        test("should stay idle while the query is idle") {
            reduce(Input.Idle, listOf(jerusalem)).suggestionResults shouldBe SearchResultState.Idle
        }

        test("should stay idle while the query is empty") {
            reduce(Input.Empty, listOf(jerusalem)).suggestionResults shouldBe SearchResultState.Idle
        }

        test("should report no results for a query without suggestions") {
            reduce(Input.Value("zzz"), emptyList()).suggestionResults shouldBe SearchResultState.Empty
        }

        test("should carry the suggestions with their descriptions, in order") {
            reduce(Input.Value("jer"), listOf(jerusalem, withoutAddress)).suggestionResults shouldBe
                SearchResultState.Suggestions(listOf(jerusalem, withoutAddress))
        }
    }
})
