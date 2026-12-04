import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Release signing comes from a properties file outside the project, referenced by
// nothingtoolkit.keystoreProperties in local.properties (or the SIGNING_* environment variables on CI).
// Editions: "core" is the public app; "full" adds private modules that live in src/full and libs/
// (both ignored by git) and only exists when those sources are present on this machine.
val hasFullEdition = file("src/full").isDirectory

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val releaseSigning: Map<String, String>? = run {
    System.getenv("SIGNING_STORE_FILE")?.let { file ->
        return@run mapOf(
            "storeFile" to file,
            "storePassword" to System.getenv("SIGNING_STORE_PASSWORD").orEmpty(),
            "keyAlias" to System.getenv("SIGNING_KEY_ALIAS").orEmpty(),
            "keyPassword" to System.getenv("SIGNING_KEY_PASSWORD").orEmpty(),
        )
    }
    val path = localProps.getProperty("nothingtoolkit.keystoreProperties") ?: return@run null
    val file = File(path).takeIf { it.exists() } ?: return@run null
    Properties().apply { file.inputStream().use { load(it) } }
        .let { p -> p.stringPropertyNames().associateWith { p.getProperty(it) } }
}

android {
    namespace = "com.rix.nothingtoolkit"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.rix.nothingtoolkit"
        minSdk = 31
        targetSdk = 37
        versionCode = 100000
        versionName = "1.0.0"
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = file(releaseSigning.getValue("storeFile"))
                storePassword = releaseSigning["storePassword"]
                keyAlias = releaseSigning["keyAlias"]
                keyPassword = releaseSigning["keyPassword"]
            }
        }
    }

    buildTypes {
        release {
            if (releaseSigning != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    flavorDimensions += "edition"
    productFlavors {
        create("core") { dimension = "edition" }
        if (hasFullEdition) create("full") {
            dimension = "edition"
            proguardFiles("src/full/proguard-full.pro")
        }
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":feature:capsule"))
    implementation(project(":feature:essential"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate.ktx)
    // Private libraries of the full edition (kept out of the repository, see .gitignore).
    if (hasFullEdition) "fullImplementation"(fileTree("libs") { include("*.aar") })

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
}
