plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.core.ai"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(project(":core")) // to get hold of ApiError from core module, that extends AppError
    /* Outside the BoM on purpose: BoM 34 (first with firebase-ai) drops the -ktx artifacts other modules still use. */
    implementation(libs.firebase.ai)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
