plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "se.passagerartv"
    compileSdk = 35

    defaultConfig {
        applicationId = "se.passagerartv"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Fast nyckel (bara för egen sideload) så att nya versioner kan installeras ovanpå gamla.
    signingConfigs {
        create("shared") {
            storeFile = file("passagerartv.keystore")
            storePassword = "passagerartv"
            keyAlias = "passagerartv"
            keyPassword = "passagerartv"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Android Auto (Car App Library): navigationsmall ger oss en egen yta att rita på.
    implementation("androidx.car.app:app:1.4.0")
    // MediaSession + MediaBrowserService: rattknapparna och mediakortet i Android Auto.
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.core:core-ktx:1.15.0")
}
