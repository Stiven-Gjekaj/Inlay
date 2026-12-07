// SPDX-License-Identifier: GPL-3.0-or-later
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.stivengjekaj.inlay.plugin"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig { minSdk = 31 }

    buildFeatures { aidl = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
}
