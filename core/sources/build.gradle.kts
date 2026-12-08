plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.stivengjekaj.inlay.sources"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig { minSdk = 31 }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(project(":core:expr"))
    api(project(":plugin-sdk"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
