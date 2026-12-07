plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.stivengjekaj.inlay.render"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        minSdk = 31
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(project(":core:spec"))
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

// -Pinlay.recordGoldens=true writes the missing golden images of the renderer tests.
tasks.withType<Test>().configureEach {
    systemProperty("inlay.recordGoldens", providers.gradleProperty("inlay.recordGoldens").getOrElse("false"))
}
