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
        // minSdk 24 (Android 7): core:domain uses java.nio.file and java.time (API 26) and Stream.toList (API 34).
        // Desugaring rewrites those calls in every module of the APK, so they also run on Android 7.0-13.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += listOf("opus", "webp", "db") }
    assetPacks += listOf(":asset_packs:pack_core", ":asset_packs:pack_voice_male")
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTour*' -Pscreenshots
        if (project.hasProperty("screenshots")) {
            unitTests.all {
                it.systemProperty("camviet.screenshots", "true")
                it.systemProperty("roborazzi.test.record", "true")
            }
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs.nio)
    implementation(project(":core:designsystem"))
    implementation(project(":core:content"))
    implementation(project(":core:progress"))
    implementation(project(":core:assets"))
    implementation(project(":core:ads"))
    implementation(project(":core:domain"))
    implementation(project(":core:audio"))
    implementation(project(":feature:home"))
    implementation(project(":feature:lesson"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:practice"))
    implementation(libs.work.runtime.ktx)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.room.runtime)
    testImplementation(libs.kotlinx.coroutines.test)
    // Screenshot tour (ScreenshotTour, run with -Pscreenshots).
    testImplementation(libs.roborazzi)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Content DB and pack_core assets are generated from /content.
tasks.named("preBuild") { dependsOn(":tools:content-builder:buildContent") }

/**
 * Learning, listening and quiz screens must have no code path to ads (TECH_DESIGN_PHASE1 §2.1).
 * Reads the build files of the learning modules and everything they depend on; fails if any
 * reaches :core:ads. Runs before every build.
 */
val checkLearningScreensAdFree by tasks.registering {
    group = "verification"
    val root = rootDir
    val learningModules = listOf(":feature:lesson", ":feature:quiz", ":feature:home", ":feature:settings", ":feature:practice")
    inputs.files(fileTree(root) { include("feature/*/build.gradle.kts", "core/*/build.gradle.kts") })
    doLast {
        val projectDep = Regex("""project\(\"(:[a-z:_-]+)\"\)""")
        fun deps(path: String): List<String> {
            val f = File(root, path.removePrefix(":").replace(':', '/') + "/build.gradle.kts")
            return if (f.exists()) projectDep.findAll(f.readText()).map { it.groupValues[1] }.toList() else emptyList()
        }
        for (m in learningModules) {
            val seen = mutableSetOf<String>()
            val queue = ArrayDeque(listOf(m to listOf(m)))
            while (queue.isNotEmpty()) {
                val (p, chain) = queue.removeFirst()
                if (!seen.add(p)) continue
                if (p == ":core:ads") throw GradleException("Ads reachable from a learning screen: ${chain.joinToString(" -> ")}")
                deps(p).forEach { queue.addLast(it to chain + it) }
            }
        }
    }
}
tasks.named("preBuild") { dependsOn(checkLearningScreensAdFree) }
