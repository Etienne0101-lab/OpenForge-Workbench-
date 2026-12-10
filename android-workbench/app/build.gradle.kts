plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.openforge.workbench"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.openforge.workbench"
        minSdk = 24
        targetSdk = 34
        versionCode = 5
        versionName = "1.2.2"
    }

    // v1.2.2 — pinned debug keystore: every CI run is a fresh runner,
    // and a fresh runner generates a fresh random debug key, so each
    // Gradle build was signed with a different key and could never
    // install over the previous one (and every uninstall wipes the
    // app's chats and settings). The keystore lives in the repo as
    // debug.keystore.b64 (a debug key is not a secret) and CI decodes
    // it before building, so all Gradle builds share one signing key.
    signingConfigs {
        getByName("debug") {
            storeFile = file("../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.10.1")
}

// >>> OpenForge Android signing (managed by the workbench) >>>
// Env-driven release signing for CI (GitHub Actions). The guard keeps
// local builds working: without SIGNING_KEY_STORE_PATH set, this block
// is inert and the project's own signing setup applies.
// v1.2.1: blank counts as unset — CI exports the secret as an env var,
// which is an empty string (not null) when the secret does not exist.
if (System.getenv("SIGNING_KEY_STORE_PATH")?.isNotBlank() == true) {
    android {
        signingConfigs {
            create("release") {
                storeFile = file(System.getenv("SIGNING_KEY_STORE_PATH"))
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}
// <<< OpenForge Android signing (managed by the workbench) <<<
