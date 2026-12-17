import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.newrelic)
}

// Settings that differ per machine live in local.properties (not committed).
// See local.properties.example.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun localProp(key: String, default: String) = localProps.getProperty(key)?.takeIf { it.isNotBlank() } ?: default

android {
    namespace = "com.cubeapm.cubeshop.android.kotlin"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.cubeapm.cubeshop.android.kotlin"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        // `make run` forwards the device's localhost:8000 to your machine with
        // `adb reverse`, so the same URL works on emulators and USB devices.
        buildConfigField("String", "BACKEND_URL", "\"${localProp("backend.url", "http://localhost:8000")}\"")

        // New Relic agent settings, see local.properties.example.
        buildConfigField("String", "NEW_RELIC_APP_TOKEN", "\"${localProp("newrelic.appToken", "")}\"")
        buildConfigField("String", "NEW_RELIC_COLLECTOR", "\"${localProp("newrelic.collectorAddress", "")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.newrelic.agent)
}
