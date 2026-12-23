plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.antidetect"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.antidetect"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.2-gecko"
    }

    buildTypes {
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

    packaging {
        // GeckoView содержит .so — исключаем лишние ABI, чтобы APK не раздувался
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    // GeckoView: arm64-v8a (99% современных Android-устройств)
    implementation("org.mozilla.geckoview:geckoview-arm64-v8a:128.0.20240725162350")
}
