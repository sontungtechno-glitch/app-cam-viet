plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "vn.camviet.audio"
    compileSdk = 37
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Plays pre-generated clips from asset packs only (no streaming, no TTS): TECH_DESIGN_PHASE1 §1, §2.2.
dependencies {
    api(project(":core:domain"))
    implementation(project(":core:assets"))
    implementation(libs.media3.exoplayer)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
}
