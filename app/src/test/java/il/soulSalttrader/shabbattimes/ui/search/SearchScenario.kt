package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.settings.FakeOneTimeMessageTracker
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.event.SearchEvent
import il.soulSalttrader.shabbattimes.ui.viewModel.SearchViewModel
import il.soulSalttrader.shabbattimes.useCase.GetLocationSuggestionsUseCase
import il.soulSalttrader.shabbattimes.useCase.SaveLocationUseCase
import io.mockk.mockk
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** Drives a SearchViewModel on virtual time, with a subscriber like the UI has. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SearchScenario(private val scope: TestScope) {
    val repository = FakeAutocompleteRepository()
    val effects = mutableListOf<UiEffect>()

    private val viewModel = SearchViewModel(
        saveLocationUseCase = SaveLocationUseCase(mockk(relaxed = true)),
        getLocationSuggestion = GetLocationSuggestionsUseCase(repository),
        oneTimeMessageTracker = FakeOneTimeMessageTracker(),
    )

    val results: SearchResultState get() = viewModel.state.value.suggestionResults

    init {
        val eager = UnconfinedTestDispatcher(scope.testScheduler)
        scope.backgroundScope.launch(eager) { viewModel.state.collect {} }
        scope.backgroundScope.launch(eager) { viewModel.effects.collect { effects += it } }
    }

    fun type(query: String) = dispatch(SearchEvent.QueryChanged(query))

    fun select(suggestion: LocationSuggestion) =
        dispatch(SearchEvent.SuggestionSelected(suggestion.location))

    fun advanceBy(duration: Duration) {
        scope.advanceTimeBy(duration)
        scope.runCurrent()
    }

    /** Long enough for the debounce and the fake's latency. */
    fun settle() = advanceBy(1.seconds)

    private fun dispatch(event: SearchEvent) {
        viewModel.dispatch(event)
        scope.runCurrent()
    }
}
