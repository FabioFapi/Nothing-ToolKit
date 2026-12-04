// User settings (DataStore) and the shared state of the accessibility service.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rix.nothingtoolkit.core.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 31
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.ktx)
}
