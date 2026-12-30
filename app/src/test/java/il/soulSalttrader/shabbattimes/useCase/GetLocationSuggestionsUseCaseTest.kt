package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.AutocompleteRepository
import il.soulSalttrader.shabbattimes.ui.search.jerusalemSuggestion
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.net.SocketTimeoutException

class GetLocationSuggestionsUseCaseTest : FunSpec({
    lateinit var repository: AutocompleteRepository
    lateinit var useCase: GetLocationSuggestionsUseCase

    beforeTest {
        repository = mockk()
        useCase = GetLocationSuggestionsUseCase(repository)
    }

    context("queries below the minimum length") {
        listOf("", " ", "a", " a ", "  \n").forEach { query ->
            test("should answer with an empty list without calling the repository for '$query'") {
                useCase(query) shouldBe NetworkResult.Success(emptyList())
                coVerify(exactly = 0) { repository.autocomplete(any()) }
            }
        }
    }

    context("queries of at least the minimum length") {
        test("should pass the trimmed query on") {
            coEvery { repository.autocomplete("je") } returns NetworkResult.Success(listOf(jerusalemSuggestion()))

            useCase("  je ") shouldBe NetworkResult.Success(listOf(jerusalemSuggestion()))
            coVerify(exactly = 1) { repository.autocomplete("je") }
        }

        test("should return a repository failure unchanged") {
            val failure = NetworkResult.Failure(BackendException.Timeout(SocketTimeoutException()))
            coEvery { repository.autocomplete(any()) } returns failure

            useCase("jerusalem") shouldBe failure
        }
    }
})
