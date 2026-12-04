plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "vn.camviet.assets"
    compileSdk = 37
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:domain"))
    implementation(libs.play.asset.delivery)
    implementation(libs.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
