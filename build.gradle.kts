// Media3 Transformer and Effect modules provide frame-level permanent video watermark export.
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
    }
    buildFeatures { compose = true }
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
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-extensions:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("androidx.media3:media3-transformer:1.5.1")
    // FIX: Transformer butuh ExoPlayer di runtime untuk decode video. Tanpa ini export bisa
    // NoClassDefFoundError / gagal di sebagian device, padahal di emulator terlihat jalan.
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    // FIX: camera-camera2 saja tidak menjamin camera-core terekspos di semua varian build.
    implementation("androidx.camera:camera-core:1.4.1")
    // FIX: coroutine + lifecycle-viewmodel dipakai implisit (launch/withContext). Deklarasikan eksplisit.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
