plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.emark.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.emark.app"
        minSdk = 29 // NOTE: READ_MEDIA_* hanya API 33+. Di bawah itu pakai READ_EXTERNAL_STORAGE (lihat Manifest).
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        // UI currently ships in Indonesian and English; discard unused locale payloads.
        resourceConfigurations += listOf("en", "id")
    }
    buildFeatures { compose = true }
    buildTypes {
        debug {
            // Debug tetap bisa dipasang dan di-debug, tetapi kode/resource yang tidak terpakai dibuang.
            isDebuggable = true
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-extensions:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    // Camera core dipakai langsung oleh implementasi kamera.
    implementation("androidx.camera:camera-core:1.4.1")
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.muxer)
    // Samakan versi coroutine dengan version catalog.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("net.sf.kxml:kxml2:2.3.0")
}
