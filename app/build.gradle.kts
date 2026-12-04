plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "vn.camviet.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "vn.camviet.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        // Google sample AdMob app ID until the owner's AdMob account is set up.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += listOf("opus", "webp", "db") }
    assetPacks += listOf(":asset_packs:pack_core")
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:content"))
    implementation(project(":core:progress"))
    implementation(project(":core:assets"))
    implementation(project(":core:ads"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
}

// Content DB and pack_core assets are generated from /content.
tasks.named("preBuild") { dependsOn(":tools:content-builder:buildContent") }
