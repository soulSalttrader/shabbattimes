package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.di.GeoapifyService
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.network.GeoapifyApi
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.dto.GeoapifyResponseDto
import il.soulSalttrader.shabbattimes.repository.GeocodingReverseRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers

class GeocodingReverseRepositoryTest : FunSpec({
    test("should treat an empty answer as a success without a place") {
        val api = mockk<GeoapifyApi>()

        coEvery {
            api.reverseGeocode(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
            ) } returns GeoapifyResponseDto(results = emptyList())

        val service = mockk<GeoapifyService>()
        every { service.api } returns api

        val repository = GeocodingReverseRepository(service, Dispatchers.Unconfined)

        repository.reverse(Coordinates(0.0, -30.0)) shouldBe NetworkResult.Success(null)
    }
})
