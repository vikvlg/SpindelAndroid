plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.vik.spindel.core.metrics.testdata"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 29
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

}

dependencies {
    implementation(project(":core:metrics:api"))
}