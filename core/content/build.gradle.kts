plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
}

android {
    namespace = "vn.camviet.content"
    compileSdk = 37
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(project(":core:domain"))
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

ksp { arg("room.generateKotlin", "true") }

// The schema test opens the DB produced by tools/content-builder with Room.
tasks.withType<Test>().configureEach {
    dependsOn(":tools:content-builder:buildContent")
    systemProperty("contentDb", rootProject.file("app/src/main/assets/content/content.db").absolutePath)
}
