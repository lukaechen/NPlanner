plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    testOptions { unitTests.isReturnDefaultValues = true }
    namespace = "at.lukaechen.nplanner"
    compileSdk = 35

    defaultConfig {
        applicationId = "at.lukaechen.nplanner"
        minSdk = 26
        targetSdk = 35
        versionName = "0.99.37"
        // Derived from versionName (1.2.3 -> 1002003), so every build of one version has the same code and a
        // higher version always has a higher code, no matter which branch or workflow run built it.
        versionCode = versionName!!.split(".").map { it.toInt() }.let { (major, minor, patch) ->
            require(minor < 1000 && patch < 1000) { "versionName-Teile muessen unter 1000 bleiben" }
            major * 1_000_000 + minor * 1_000 + patch
        }
    }

    signingConfigs {
        // Without a key (local tests, pull requests from forks) Gradle still configures; the release APK stays unsigned.
        System.getenv("NPLANNER_KEYSTORE_PATH")?.let { path ->
            create("release") {
                storeFile = file(path)
                storePassword = System.getenv("NPLANNER_KEYSTORE_PASSWORD") ?: error("NPLANNER_KEYSTORE_PASSWORD fehlt")
                keyAlias = System.getenv("NPLANNER_KEY_ALIAS") ?: error("NPLANNER_KEY_ALIAS fehlt")
                keyPassword = System.getenv("NPLANNER_KEY_PASSWORD") ?: error("NPLANNER_KEY_PASSWORD fehlt")
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            // Code only: resource shrinking would drop the fonts that are looked up by name (ntype_82).
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

// Room writes the schema of every database version here; migrations are checked against it.
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Real org.json for local unit tests; android.jar only has stubs.
    testImplementation("org.json:json:20240303")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    // Installs the bundled baseline profiles (Compose ships its own) at first run, also for APKs not installed from Play.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // Home screen widgets
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.datastore:datastore-preferences-core:1.1.1")
}
