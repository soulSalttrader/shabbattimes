package il.soulSalttrader.shabbattimes.remote.backend.support

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Recorded exchanges below [root], addressed by their path without extension: "solartimes/v1/error-internal".
 * */
internal class ContractFixtureSet(private val root: File) {
    fun all(prefix: String = ""): List<ContractFixture> =
        root.walkTopDown()
            .filter { it.isFile && it.extension == "json" && it.name.startsWith(prefix) }
            .map { file ->
                val json = Json.parseToJsonElement(file.readText()).jsonObject
                ContractFixture(
                    id = file.relativeTo(root).invariantSeparatorsPath.removeSuffix(".json"),
                    status = json.getValue("status").jsonPrimitive.int,
                    body = json.getValue("body").jsonObject,
                )
            }
            .sortedBy { it.id }
            .toList()

    fun errors(): List<ContractFixture> = all("error-")

    fun success(area: String): List<ContractFixture> =
        all("success-").filter { it.area == area }.ifEmpty {
            error("No success fixtures for area '$area'. Areas: ${all().map { it.area }.distinct().joinToString()}")
        }

    fun byId(id: String): ContractFixture {
        val all = all()
        return all.firstOrNull { it.id == id }
            ?: error("No fixture '$id'. Known: ${all.joinToString { it.id }}")
    }
}
