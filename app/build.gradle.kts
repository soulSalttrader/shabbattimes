import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.ktlint)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
}

fun config(property: String, env: String): String? =
    localProperties.getProperty(property)
        ?: providers.gradleProperty(property).orNull
        ?: System.getenv(env)

android {
    namespace = "il.soulSalttrader.shabbattimes"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "il.soulSaltrader.shabbattimes"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "v0.12.4"

//        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunner = "il.soulSalttrader.shabbattimes.HiltTestRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"

        val secretsFile by lazy {
            rootProject.file("secrets.properties")
        }

        val geoApiKey: String by lazy {
            val properties = Properties()

            secretsFile
                .takeIf { it.exists() && it.isFile }
                ?.inputStream()
                ?.use { properties.load(it) }

            properties.getProperty("geoapify.api.key")
                ?: System.getenv("GEOAPIFY_API_KEY")
                ?: error("GEOAPIFY_API_KEY environment variable is required!")
        }

        buildConfigField(
            type = "String",
            name = "GEOAPIFY_API_KEY",
            value = "\"$geoApiKey\"",
        )
    }

    buildTypes {
        debug {
            buildConfigField(
                "String", "BACKEND_BASE_URL",
                "\"${config("backend.base.url", "BACKEND_BASE_URL") ?: "http://localhost:8080/"}\"",
            )
        }

        release {
            buildConfigField(
                "String", "BACKEND_BASE_URL",
                "\"${config("backend.base.url.release", "BACKEND_BASE_URL_RELEASE") ?: ""}\"",
            )

            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            pickFirsts += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }

    testOptions {
        unitTests { isReturnDefaultValues = true }
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
    }
}

kotlin {
    jvmToolchain(17)
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {

    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlinx.collections.immutable)

    // UI
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.material)
    implementation(libs.reorderable)

    // Navigation
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    // Dependency Injection
    implementation(libs.hilt)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // Network
    implementation(libs.retrofit)
    implementation(libs.kotlinx.serialization.converter)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.okhttp.mockwebserver)

    // Location
    implementation(libs.play.services.location)

    // Persistence
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Unit Testing
    testImplementation(libs.junit4)
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.androidx.test.runner)
    testImplementation(libs.robolectric)

    // UI / Instrumented Testing
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.uiautomator)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestUtil(libs.androidx.orchestrator)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(libs.mockk.android)

    // Debug
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

ktlint {
    version.set(libs.versions.ktlint.engine.get())
    android.set(true) // enables Android-specific rule adjustments
    ignoreFailures.set(false) // fail the build on violations (enforced in CI)
    verbose.set(true) // prints per-file processing, useful for debugging

    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.PLAIN)
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.CHECKSTYLE) // XML report, for CI annotations
    }

    filter {
        exclude("**/generated/**") // skip KSP/Hilt/Room generated code
        exclude("**/build/**")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()

    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(21)
    }

    // show test results in console
    testLogging {
        events("passed", "skipped", "failed")
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }

    // timeout per test
    systemProperty("kotest.framework.timeout", "10000")

    // fail fast — stop on first failure
//    failFast = true

    // increase heap if tests are memory intensive
//    maxHeapSize = "1g"

    // parallel execution
//    maxParallelForks = Runtime.getRuntime().availableProcessors()
}
