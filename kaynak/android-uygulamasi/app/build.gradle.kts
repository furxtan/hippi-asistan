plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "ai.hippi.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "ai.hippi.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 19
        versionName = "2.7.0"
    }
    signingConfigs {
        create("hippi") {
            storeFile = file(System.getenv("HIPPI_KS") ?: "hippi.keystore")
            storePassword = System.getenv("HIPPI_KS_PASS"); keyAlias = "hippi"; keyPassword = System.getenv("HIPPI_KS_PASS")
        }
    }
    buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("hippi") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}
dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
