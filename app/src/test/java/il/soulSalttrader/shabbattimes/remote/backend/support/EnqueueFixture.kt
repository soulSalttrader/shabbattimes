package il.soulSalttrader.shabbattimes.remote.backend.support

import mockwebserver3.MockWebServer

internal fun MockWebServer.enqueueFixture(id: String) {
    val fixture = ContractFixtures.byId(id)
    enqueueJson(fixture.status, fixture.body.toString())
}
