plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "se.bilbio"
    compileSdk = 35

    defaultConfig {
        applicationId = "se.bilbio"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Samma fasta nyckel som Bambu Live (bara för egen sideload) så att uppdateringar kan installeras ovanpå.
    signingConfigs {
        create("shared") {
            storeFile = rootProject.file("app/bambulive.keystore")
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

dependencies {
    implementation("androidx.car.app:app:1.4.0")
    implementation("androidx.car.app:app-projected:1.4.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-common:2.8.7")
}
