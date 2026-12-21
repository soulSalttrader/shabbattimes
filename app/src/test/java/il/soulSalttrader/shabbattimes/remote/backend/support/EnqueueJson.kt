package il.soulSalttrader.shabbattimes.remote.backend.support

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer

internal fun MockWebServer.enqueueJson(status: Int, body: String, vararg headers: Pair<String, String>) {
    enqueue(
        MockResponse.Builder().code(status).addHeader("Content-Type", "application/json")
            .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
            .body(body).build()
    )
}
