// Plugins shared by JVM and Android modules. Android Gradle Plugin is declared
// only in Android modules so JVM-only builds never need Google Maven.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
}
