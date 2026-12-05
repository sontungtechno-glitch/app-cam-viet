pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android(\\..*)?")
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.google\\..*")
                includeGroupByRegex("org\\.chromium\\..*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android(\\..*)?")
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.google\\..*")
                includeGroupByRegex("org\\.chromium\\..*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "app-cam-viet"

// Pure Kotlin/JVM modules: build anywhere (no Android SDK needed).
include(":core:domain")
include(":tools:content-builder")

// Android modules: included only when an Android SDK is available
// (ANDROID_HOME / ANDROID_SDK_ROOT or local.properties with sdk.dir).
val hasAndroidSdk = !System.getenv("ANDROID_HOME").isNullOrBlank() ||
    !System.getenv("ANDROID_SDK_ROOT").isNullOrBlank() ||
    file("local.properties").let { it.exists() && it.readText().contains("sdk.dir") }

if (hasAndroidSdk) {
    include(":app")
    include(":core:designsystem")
    include(":core:content")
    include(":core:progress")
    include(":core:assets")
    include(":core:ads")
    include(":asset_packs:pack_core")
    // Learning engine + offline (T4-01)
    include(":core:audio")
    include(":feature:home")
    include(":feature:lesson")
    include(":feature:quiz")
    include(":feature:settings")
    include(":feature:practice")
    include(":asset_packs:pack_voice_male")
} else {
    logger.lifecycle("Android SDK not found: building JVM modules only (:core:domain, :tools:content-builder).")
}
