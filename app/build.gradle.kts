plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlinxSerialization)   // 👈 IMPORTANTE
}

android {
    namespace = "com.example.nuevohana"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.nuevohana"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true   // ⭐ ESTO ACTIVA COMPOSE (NO EL PLUGIN ✖)
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"  // ⭐ COMPATIBLE con Compose 2024.09.00
    }
}

dependencies {

    // ---------- ANDROIDX ----------
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // ---------- COMPOSE ----------
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // ---------- SUPABASE 3.1.4 ----------
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.core)
    implementation(libs.supabase.postgrest)

    // ---------- KTOR CLIENT (necesario para Supabase) ----------
    implementation(libs.ktor.okhttp)

    // ---------- JSON SERIALIZATION ----------
    implementation(libs.kotlinx.serialization)
}

