plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.nicitaacom.alarm"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.nicitaacom.alarm"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        // phones are ARM, the x86 copies are for emulators on a computer
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Alarm's texts are English, so the translated texts of the libraries go
    androidResources { localeFilters += "en" }

    // a list of library versions that Google Play reads, Alarm is not on Play
    dependenciesInfo { includeInApk = false }

    // GitHub Actions passes the signing key here. Without it the computer's own debug key signs
    System.getenv("SIGNING_KEYSTORE_FILE")?.let { signingConfigs.getByName("debug").storeFile = file(it) }

    buildTypes {
        release {
            // R8 drops the code and resources nothing uses, most of the Compose libraries
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true }

    // a smaller download: the code and the .so files are packed, the phone unpacks them when it installs
    packaging {
        dex { useLegacyPackaging = true }
        jniLibs { useLegacyPackaging = true }
        // read only by kotlin-reflect and the coroutine debugger, Alarm has neither
        resources {
            excludes += listOf(
                "**/*.kotlin_builtins",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "META-INF/*.version",
            )
        }
    }
}

// no start-up hint files (assets/dexopt): a few KB, Android builds its own hints while Alarm is used
tasks.matching { it.name.contains("ReleaseArtProfile") }.configureEach { enabled = false }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    testImplementation(libs.junit)
}
