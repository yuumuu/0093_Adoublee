plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.adoublee"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.adoublee"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val cloudBaseUrl = (project.findProperty("cloudBaseUrl") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "https://adoublee.wasmer.app/api/v1/"
        buildConfigField("String", "CLOUD_BASE_URL", "\"$cloudBaseUrl\"")
        buildConfigField("String", "LOCAL_EMULATOR_BASE_URL", "\"http://10.0.2.2:8000/api/v1/\"")
        buildConfigField("String", "LOCAL_DEVICE_BASE_URL", "\"http://127.0.0.1:8000/api/v1/\"")
    }

    buildTypes {
        val cloudBaseUrl = (project.findProperty("cloudBaseUrl") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "https://adoublee.wasmer.app/api/v1/"
        debug {
            val debugBaseUrl = (project.findProperty("debugBaseUrl") as? String)
                ?.takeIf { it.isNotBlank() }
                ?: cloudBaseUrl
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
        }
        release {
            val releaseBaseUrl = (project.findProperty("releaseBaseUrl") as? String)
                ?.takeIf { it.isNotBlank() }
                ?: cloudBaseUrl
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}