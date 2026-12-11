plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Set as GitHub repository variables (Settings → Secrets and variables → Actions → Variables)
// or in ~/.gradle/gradle.properties. Empty = license server not connected.
val minoApiBase: String = System.getenv("MINO_API_BASE") ?: (project.findProperty("minoApiBase") as String? ?: "")
val minoPublicKey: String = System.getenv("MINO_PUBLIC_KEY") ?: (project.findProperty("minoPublicKey") as String? ?: "")

android {
    namespace = "com.mino.pooltrainer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mino.pooltrainer"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "0.2.0"
        buildConfigField("String", "LICENSE_API_BASE", "\"$minoApiBase\"")
        buildConfigField("String", "LICENSE_PUBLIC_KEY", "\"$minoPublicKey\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    // Phase 1: lint runs and its report is uploaded, but warnings don't fail the build yet.
    lint { abortOnError = false }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    implementation("org.bouncycastle:bcprov-jdk18on:1.78.1") // Ed25519 on all supported Android versions

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
