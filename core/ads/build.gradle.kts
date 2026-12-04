plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "vn.camviet.ads"
    compileSdk = 36
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:domain"))
    implementation(libs.ump)
    implementation(libs.gma.next.gen)
    implementation(libs.kotlinx.coroutines.android)
}
