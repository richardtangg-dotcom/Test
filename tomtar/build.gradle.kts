plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "se.tomtar"
    compileSdk = 35

    defaultConfig {
        applicationId = "se.tomtar.frostglas"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Samma fasta nyckel som Bambu Live (bara för egen sideload), så uppdateringar kan installeras ovanpå.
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

    // Animationen är samma fil som webbversionen: julanimation/index.html
    sourceSets["main"].assets.srcDirs(rootProject.file("julanimation"))

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
}
