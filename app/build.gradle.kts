plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.agle.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.agle.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "0.7.0"

        // Phones are 64-bit or 32-bit ARM. This keeps the APK smaller.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // Fixed test key, so each new build installs over the old one without uninstalling.
    // For testing only; a private release key will be used before any public release.
    signingConfigs {
        getByName("debug") {
            storeFile = file("agle-test.keystore")
            storePassword = "agletest"
            keyAlias = "agle"
            keyPassword = "agletest"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Runs the on-device image model (Image Shield).
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2")
}
