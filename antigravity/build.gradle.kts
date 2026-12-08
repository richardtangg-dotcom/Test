plugins {
    id("com.android.application")
}

android {
    namespace = "se.antigravity.shortcut"
    compileSdk = 35

    defaultConfig {
        applicationId = "se.antigravity.shortcut"
        minSdk = 26
        targetSdk = 35
        versionCode = 6
        versionName = "2.4"
    }

    // Samma fasta sideload-nyckel som Bambu Live, så uppdateringar kan installeras ovanpå.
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
}
