plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sofi.universal"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sofi.universal"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // AI Host backend base URL. Empty by default -> AI host disabled and no
        // network request is made. Set a non-empty https:// URL for real builds.
        buildConfigField("String", "AI_HOST_BASE_URL", "\"\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions { jvmTarget = "1.8" }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":permissions"))
    implementation(project(":secure-storage"))
    implementation(project(":device-bridge"))
    implementation(project(":tools"))
    implementation(project(":voice"))
    implementation(project(":samsung"))
    implementation(project(":assistant"))
    implementation(project(":overlay"))
    implementation(project(":wallpaper"))
    implementation(project(":ai-host"))

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.compose.ui:ui:1.5.4")
    implementation("androidx.compose.material3:material3:1.1.2")
}