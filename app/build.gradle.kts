import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

val localProperties = rootProject.layout.projectDirectory.file("local.properties")

val tmdbApiKey: String = providers.fileContents(localProperties)
    .asText
    .map { text ->
        Properties().apply { load(text.reader()) }.getProperty("TMDB_API_KEY", "")
    }
    .getOrElse("")

if (tmdbApiKey.isBlank()) {
    logger.warn("TMDB_API_KEY is missing. Add it to local.properties.")
}

android {
    namespace = "com.app.mymovie"
    compileSdk {
        // Compose BOM 2026.12.00 and Coil 3.7.0 require API 37 minor revision 1 to compile.
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.app.mymovie"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbApiKey\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // OkHttp detects Android at runtime and calls android.util.Log, which is a stub in unit tests.
        unitTests.isReturnDefaultValues = true
    }
}

kover {
    reports {
        filters {
            excludes {
                // Allowed exclusions only (AGENTS.md section 9).
                classes(
                    "*.BuildConfig",
                    "*.ComposableSingletons*",
                    "com.app.mymovie.MainActivity",
                    "com.app.mymovie.MovieApplication"
                )
                packages(
                    "com.app.mymovie.di",
                    "com.app.mymovie.core.ui.theme"
                )
                annotatedBy("androidx.compose.runtime.Composable")
            }
        }
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

ktlint {
    version.set(libs.versions.ktlint)
    android.set(true)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom(
        "src/main/java",
        "src/test/java"
    )
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.lottie.compose)
    implementation(libs.youtube.player.core)
    // HTTP inspector in debug only; release gets the no-op artifact with the same API.
    debugImplementation(libs.chucker)
    releaseImplementation(libs.chucker.no.op)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(platform(libs.okhttp.bom))
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
