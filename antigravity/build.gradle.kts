plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "se.antigravitywidget"
    compileSdk = 35

    defaultConfig {
        applicationId = "se.antigravitywidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Samma fasta nyckel som Bambu Live (bara för egen sideload) så att uppdateringar kan installeras ovanpå.
    signingConfigs {
        create("shared") {
            storeFile = file("../app/bambulive.keystore")
            storePassword = "bambulive"
            keyAlias = "bambulive"
            keyPassword = "bambulive"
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
