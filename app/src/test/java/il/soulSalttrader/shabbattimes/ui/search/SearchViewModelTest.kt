package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import java.net.SocketTimeoutException
import kotlin.time.Duration.Companion.milliseconds

class SearchViewModelTest : FunSpec({
    val suggestions = SearchResultState.Suggestions(listOf(jerusalemSuggestion()))
    val timeout = BackendException.Timeout(SocketTimeoutException())

    context("loading") {
        test("should show Loading until the result arrives") {
            searchTest {
                type("jer")
                results shouldBe SearchResultState.Loading

                advanceBy(299.milliseconds)
                results shouldBe SearchResultState.Loading
                repository.queries.shouldBeEmpty()

                settle()
                results shouldBe suggestions
                repository.queries shouldBe listOf("jer")
            }
        }

        listOf("", "j", " j ").forEach { query ->
            test("should be Idle at once, without a request, for '$query'") {
                searchTest {
                    type(query)
                    results shouldBe SearchResultState.Idle

                    settle()
                    results shouldBe SearchResultState.Idle
                    repository.queries.shouldBeEmpty()
                }
            }
        }

        test("should not stay Loading when only surrounding spaces change") {
            searchTest {
                type("jer")
                advanceBy(100.milliseconds)
                type("jer ")
                settle()

                results shouldBe suggestions
                repository.queries shouldBe listOf("jer")
            }
        }
    }

    context("a new query") {
        test("should not show the previous Empty") {
            searchTest {
                repository.answer = { NetworkResult.Success(emptyList()) }
                type("zzz")
                settle()
                results shouldBe SearchResultState.Empty

                type("zzzz")
                results shouldBe SearchResultState.Loading
            }
        }

        test("should not show the previous Failure") {
            searchTest {
                repository.answer = { NetworkResult.Failure(timeout) }
                type("jer")
                settle()

                type("jeru")
                results shouldBe SearchResultState.Loading
            }
        }
    }

    context("failures") {
        test("should show a failed request in the state, without a toast") {
            searchTest {
                repository.answer = { NetworkResult.Failure(timeout) }
                type("jer")
                settle()

                results shouldBe SearchResultState.Failure(timeout)
                effects.shouldBeEmpty()
            }
        }

        test("should keep searching after an unexpected exception") {
            searchTest {
                val boom = IllegalStateException("boom")
                repository.answer = { throw boom }
                type("jer")
                settle()
                results shouldBe SearchResultState.Failure(boom)

                repository.answer = { NetworkResult.Success(listOf(jerusalemSuggestion())) }
                type("jeru")
                settle()
                results shouldBe suggestions
            }
        }
    }

    context("selection") {
        test("should not search again for the selected name") {
            searchTest {
                type("jer")
                settle()

                val selected = jerusalemSuggestion()
                select(selected)
                type(selected.location.name) // the text field echoes the name back
                settle()

                repository.queries shouldBe listOf("jer")
                results shouldBe suggestions
            }
        }
    }
})
