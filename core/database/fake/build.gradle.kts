plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "ru.vik.spindel.core.database.fake"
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
    implementation(project(":core:database:api"))
    implementation(project(":core:brews:api"))
    implementation(project(":core:devices:api"))
    implementation(project(":core:metrics:api"))
    implementation(project(":core:metrics:testdata"))

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}