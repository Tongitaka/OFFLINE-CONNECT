plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "mg.offlineconnect.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "mg.offlineconnect.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 51
        versionName = "0.5.1"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("test.p12"); storeType = "pkcs12"
            storePassword = "offline-test"; keyAlias = "test"; keyPassword = "offline-test"
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("com.google.android.gms:play-services-nearby:19.3.0")
    implementation("com.google.crypto.tink:tink-android:1.15.0")
}
