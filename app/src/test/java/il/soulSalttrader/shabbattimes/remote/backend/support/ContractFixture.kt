package il.soulSalttrader.shabbattimes.remote.backend.support

import kotlinx.serialization.json.JsonObject

internal class ContractFixture(
    val id: String,
    val status: Int,
    val body: JsonObject,
) {
    val area: String get() = id.substringBefore('/')
    val name: String get() = id.substringAfterLast('/')
    override fun toString() = id
}
