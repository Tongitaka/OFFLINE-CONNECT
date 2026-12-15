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
        versionCode = 120
        versionName = "0.12.0"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("test.p12"); storeType = "pkcs12"
            storePassword = "offline-test"; keyAlias = "test"; keyPassword = "offline-test"
        }
        // Release: raha misy secrets GitHub (OC_KEYSTORE...) dia izany no ampiasaina,
        // raha tsy izany dia ny test.p12 ihany (mba hahafahana manavao ny app efa napetraka).
        create("release") {
            val ks = System.getenv("OC_KEYSTORE")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks); storeType = "pkcs12"
                storePassword = System.getenv("OC_STORE_PASS")
                keyAlias = System.getenv("OC_KEY_ALIAS")
                keyPassword = System.getenv("OC_KEY_PASS")
            } else {
                storeFile = file("test.p12"); storeType = "pkcs12"
                storePassword = "offline-test"; keyAlias = "test"; keyPassword = "offline-test"
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("com.google.android.gms:play-services-nearby:19.3.0")
    implementation("com.google.crypto.tink:tink-android:1.15.0")
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
}
