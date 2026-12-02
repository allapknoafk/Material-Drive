import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Release signing: keystore.properties (git-ignored) or MD_* environment variables.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.materialdrive"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "app.materialdrive"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "1.0.5"
    }

    signingConfigs {
        create("release") {
            signingValue("storeFile", "MD_STORE_FILE")?.let { storeFile = file(it) }
            storePassword = signingValue("storePassword", "MD_STORE_PASSWORD")
            keyAlias = signingValue("keyAlias", "MD_KEY_ALIAS")
            keyPassword = signingValue("keyPassword", "MD_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Phones and car boxes are ARM; x86 is only emulators and Chromebooks.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            // Reproducible builds: no git commit stamped into the APK.
            vcsInfo { include = false }
            if (signingValue("storeFile", "MD_STORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
    }

    // No Google-encrypted dependency list in the APK or bundle.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.maplibre)
    implementation(libs.materialkolor)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
