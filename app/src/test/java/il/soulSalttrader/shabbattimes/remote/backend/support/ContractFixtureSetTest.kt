package il.soulSalttrader.shabbattimes.remote.backend.support

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File
import java.nio.file.Files
import kotlin.getValue
import kotlinx.serialization.json.jsonPrimitive

@Suppress("RECEIVER_NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
class ContractFixtureSetTest : FunSpec({
    lateinit var root: File
    val fixtures by lazy { ContractFixtureSet(root) }

    fun write(path: String, status: Int, body: String) {
        File(root, path).apply { parentFile.mkdirs() }
            .writeText("""{"request":"/x","status":$status,"body":$body}""")
    }

    beforeSpec {
        root = Files.createTempDirectory("contract").toFile()
        write("solartimes/v1/error-internal.json", 500, """{"errorCode":"INTERNAL_ERROR","message":"solartimes"}""")
        write("autocomplete/v1/error-internal.json", 500, """{"errorCode":"INTERNAL_ERROR","message":"autocomplete"}""")
        write("autocomplete/v1/success-empty.json", 200, """{"code":"X","message":"m","data":[]}""")
    }

    afterSpec {
        root.deleteRecursively()
    }

    context("ids") {
        test("should address a fixture by its path below the root, without the extension") {
            fixtures.all().map { it.id } shouldContainExactlyInAnyOrder listOf(
                "solartimes/v1/error-internal",
                "autocomplete/v1/error-internal",
                "autocomplete/v1/success-empty",
            )
        }

        test("should keep same-named fixtures of different areas apart") {
            fixtures.byId("solartimes/v1/error-internal").body["message"]?.jsonPrimitive?.content shouldBe "solartimes"
            fixtures.byId("autocomplete/v1/error-internal").body["message"]?.jsonPrimitive?.content shouldBe "autocomplete"
        }

        test("should expose the area and the bare name") {
            fixtures.byId("autocomplete/v1/success-empty").let { it.area to it.name } shouldBe
                ("autocomplete" to "success-empty")
        }

        test("should list the known ids when an id is unknown") {
            shouldThrow<IllegalStateException> { fixtures.byId("error-internal") }
                .message shouldContain "solartimes/v1/error-internal"
        }
    }

    context("prefix filter") {
        test("should filter by file-name prefix across areas") {
            fixtures.errors().map { it.id } shouldContainExactlyInAnyOrder
                listOf("solartimes/v1/error-internal", "autocomplete/v1/error-internal")
        }
    }

    context("success(area)") {
        test("should return only the success fixtures of that area") {
            fixtures.success("autocomplete").map { it.id } shouldBe listOf("autocomplete/v1/success-empty")
        }

        test("should fail loudly for an area without success fixtures, naming the known areas") {
            shouldThrow<IllegalStateException> { fixtures.success("solartimes") }
                .message shouldContain "autocomplete"
        }

        test("should fail loudly for an unknown area") {
            shouldThrow<IllegalStateException> { fixtures.success("nope") }
        }
    }
})
