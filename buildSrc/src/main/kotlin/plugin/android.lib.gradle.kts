package plugin

import Config

plugins { id("com.android.library") }

android {
    compileSdk = Config.COMPILE_SDK
    defaultConfig {
        minSdk = Config.MIN_SDK
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = Config.javaVersion
        targetCompatibility = Config.javaVersion
    }
}

// java.time support on Android 7 (API 24/25), including library instrumentation APKs.
dependencies { coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5") }
