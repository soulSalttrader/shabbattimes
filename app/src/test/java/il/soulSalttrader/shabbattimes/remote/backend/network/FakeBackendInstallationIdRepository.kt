package il.soulSalttrader.shabbattimes.remote.backend.network

import il.soulSalttrader.shabbattimes.installation.domain.InstallationIdRepository
import kotlin.uuid.Uuid

internal class FakeBackendInstallationIdRepository(
    val id: Uuid = Uuid.random(),
    var failures: Int = 0,
) : InstallationIdRepository {
    var calls = 0
    override suspend fun getOrCreate(): Uuid {
        calls++
        if (failures > 0) { failures--; error("storage unavailable") }
        return id
    }
}
