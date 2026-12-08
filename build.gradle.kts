buildscript {
    // AGP 9 built-in Kotlin override: force KGP 2.5.0 so the compiler reads
    // the metadata of the project's 2026-era androidx/other libraries.
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

// Prism Music — root build file.
// Plugins are declared here and applied per-module.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
