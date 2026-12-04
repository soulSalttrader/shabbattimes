package il.soulSalttrader.shabbattimes.remote.backend

import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendSuccessResponse
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal interface ProbeApi {
    @GET("probe")
    suspend fun probe(): BackendSuccessResponse<JsonObject>
}

internal fun probeApi(server: MockWebServer, client: OkHttpClient = OkHttpClient()): ProbeApi =
    Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(client)
        .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ProbeApi::class.java)

internal class ContractFixture(val name: String, val status: Int, val body: JsonObject)

internal object ContractFixtures {
    private val root: File = File(
        checkNotNull(ContractFixtures::class.java.classLoader?.getResource("contract")) {
            "No contract fixtures on the test classpath. Run scripts/sync-contract-fixtures.sh"
        }.toURI()
    )

    fun errors(): List<ContractFixture> = all("error-")

    fun all(prefix: String = ""): List<ContractFixture> =
        root.walkTopDown()
            .filter { it.isFile && it.extension == "json" && it.name.startsWith(prefix) }
            .map { file ->
                val json = Json.parseToJsonElement(file.readText()).jsonObject
                ContractFixture(
                    file.nameWithoutExtension,
                    json.getValue("status").jsonPrimitive.int,
                    json.getValue("body").jsonObject,
                )
            }.toList()


    fun byName(name: String) = all().single { it.name == name }
}

internal fun testRetrofit(server: MockWebServer, client: OkHttpClient = OkHttpClient()): Retrofit =
    Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(client)
        .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
        .build()

internal fun MockWebServer.enqueueJson(status: Int, body: String, vararg headers: Pair<String, String>) {
    enqueue(
        MockResponse.Builder().code(status).addHeader("Content-Type", "application/json")
            .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
            .body(body).build()
    )
}

internal fun MockWebServer.enqueueFixture(name: String) {
    val fixture = ContractFixtures.byName(name)
    enqueueJson(fixture.status, fixture.body.toString())
}
