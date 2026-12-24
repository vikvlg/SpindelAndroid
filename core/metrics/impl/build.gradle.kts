plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "ru.vik.spindel.core.metrics.impl"
    compileSdk {
        version = release(37)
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
    implementation(project(":core:database:api"))
    implementation(project(":core:network:api"))
    implementation(project(":core:kotlin"))

    implementation(libs.jakarta.inject)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}