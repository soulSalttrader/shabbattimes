package il.soulSalttrader.shabbattimes.remote.backend.support

import java.io.File

internal object ContractFixtures {
    // a missing contract/directory must only fail tests that need it
    private val classpath: ContractFixtureSet by lazy {
        ContractFixtureSet(
            File(
                checkNotNull(ContractFixtures::class.java.classLoader?.getResource("contract")) {
                    "No contract fixtures on the test classpath. Run scripts/sync-contract-fixtures.sh"
                }.toURI()
            )
        )
    }

    fun all(prefix: String = "") = classpath.all(prefix)
    fun errors() = classpath.errors()
    fun success(area: String) = classpath.success(area)
    fun byId(id: String) = classpath.byId(id)
}
