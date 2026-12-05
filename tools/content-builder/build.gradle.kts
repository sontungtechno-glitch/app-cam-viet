plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

application { mainClass.set("vn.camviet.contentbuilder.MainKt") }

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.kaml)
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.junit)
}

/** Dev build of the sample content into the app and pack_core assets. */
tasks.register<JavaExec>("buildContent") {
    group = "content"
    description = "Builds content.db + manifests from /content (dev mode: drafts and missing audio allowed)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(application.mainClass)
    val root = rootProject.layout.projectDirectory
    workingDir = root.asFile
    args(
        "--src", root.dir("content").asFile.path,
        "--out-db", root.dir("app/src/main/assets/content").asFile.path,
        "--out-pack", root.dir("asset_packs/pack_core/src/main/assets").asFile.path,
        "--pack-version", "0.1.0-dev",
        // Female (default voice) install-time in pack_core, male voice in a fast-follow pack (PO decision, two voices).
        "--voice-pack", "male=pack_voice_male",
        "--pack-dir", "pack_voice_male=" + root.dir("asset_packs/pack_voice_male/src/main/assets").asFile.path,
        "--dev",
    )
    inputs.dir(root.dir("content"))
    outputs.dir(root.dir("app/src/main/assets/content"))
    outputs.dir(root.dir("asset_packs/pack_core/src/main/assets"))
    outputs.dir(root.dir("asset_packs/pack_voice_male/src/main/assets"))
}
