import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport
import java.util.Properties

plugins {
    jacoco
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
}

/**
 * Liest eine Einstellung der App. Reihenfolge: `-P` bzw. `~/.gradle/gradle.properties`, dann `local.properties`
 * im Projekt (nicht eingecheckt, je Person), sonst [default].
 */
fun radioSetting(
    name: String,
    default: String,
): String {
    val local =
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .map { text -> Properties().apply { load(text.reader()) }.getProperty(name) }
    return providers.gradleProperty(name).orElse(local).getOrElse(default).trim()
}

android {
    namespace = "com.iu.radio_app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.iu.radio_app"
        minSdk = 25
        targetSdk = 37
        // In der Release-Pipeline aus Tag und Laufnummer gesetzt
        versionCode = providers.gradleProperty("versionCode").map(String::toInt).getOrElse(1)
        versionName = providers.gradleProperty("versionName").getOrElse("0.1.0-dev")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Backend wählen (ADR 003), Erklärung der Einstellungen in gradle.properties
        val useStubs = radioSetting("radio.stubs", default = "false").toBoolean()
        buildConfigField("boolean", "USE_STUBS", useStubs.toString())
    }

    // Signatur nur, wenn die Release-Pipeline die Secrets setzt
    val keystoreFile = System.getenv("RELEASE_KEYSTORE_FILE")
    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            // Nur zum Messen des E2E-Tests (e2e/happy-path.sh --abdeckung): JaCoCo zählt in der laufenden App mit
            enableAndroidTestCoverage = providers.gradleProperty("radio.e2eCoverage").map(String::toBoolean).getOrElse(false)
        }
        release {
            if (keystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // android.util.Log in den Stubs liefert in lokalen Tests nur Standardwerte statt einer Exception
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric braucht Manifest, Texte und Bilder der App
        unitTests.isIncludeAndroidResources = true
        // Ohne das zählt JaCoCo die von Robolectric geladenen Klassen nicht mit
        unitTests.all {
            it.extensions.configure<JacocoTaskExtension> {
                isIncludeNoLocationClasses = true
                excludes = listOf("jdk.internal.*")
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.ai)
    // Nur Debug-Builds: App Check per Debug-Token, Play Integrity scheidet ohne Play-Store-Eintrag aus (ADR 011)
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.coil.compose)
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
    testImplementation(libs.assertk)
    testImplementation(libs.kotlinx.coroutines.test)
    // Use-Case-Tests durch alle Schichten auf der JVM (ADR 006)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

/**
 * Abdeckungsbericht aus Messdaten von JaCoCo, z. B. vom E2E-Test (e2e/happy-path.sh --abdeckung).
 * `-Pradio.coverageData` nennt eine oder mehrere `.exec`- bzw. `.ec`-Dateien, durch Komma getrennt.
 * `-Pradio.coverageName` legt den Ordner unter build/reports/coverage fest.
 */
tasks.register<JacocoReport>("coverageReportFromData") {
    group = "verification"
    description = "Abdeckungsbericht aus vorhandenen Messdaten, z. B. vom E2E-Test"
    val data = providers.gradleProperty("radio.coverageData").map { files -> files.split(',').map { file(it.trim()) } }
    executionData.setFrom(data)
    // JaCoCo übergeht fehlende Dateien ohne Meldung, der Bericht wäre dann unbemerkt unvollständig
    val missing = data.map { files -> files.filterNot { it.isFile } }
    doFirst {
        if (missing.get().isNotEmpty()) throw GradleException("Messdaten nicht gefunden: ${missing.get().joinToString()}")
    }
    // Dieselben Klassen, die AGP für die Messung instrumentiert, sonst passen die Messdaten nicht
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/classes/debug/transformDebugClassesWithAsm/dirs")) {
            exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/*_Hilt*", "**/Hilt_*", "**/*_Factory*", "**/*_MembersInjector*", "**/hilt_aggregated_deps/**", "dagger/**")
        },
    )
    sourceDirectories.setFrom("src/main/java", "src/debug/java")
    val name = providers.gradleProperty("radio.coverageName").getOrElse("e2e")
    reports {
        xml.required = true
        html.required = true
        xml.outputLocation = layout.buildDirectory.file("reports/coverage/$name/report.xml")
        html.outputLocation = layout.buildDirectory.dir("reports/coverage/$name/html")
    }
}

// Übersicht der Testabdeckung je Testart (scripts/testabdeckung.sh)
apply(from = "coverage.gradle.kts")
