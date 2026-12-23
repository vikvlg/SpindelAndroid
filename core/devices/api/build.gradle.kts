plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.vik.spindel.core.devices.api"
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
    api(libs.coroutines.core)
}