plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.vik.spindel.core.database.api"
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
    api(project(":core:brews:api"))
    api(project(":core:devices:api"))
    api(project(":core:metrics:api"))
    api(libs.coroutines.core)
}