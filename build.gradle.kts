// Root build file. Plugins are declared here once and applied per module.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.chaquopy) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension>("detekt") {
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        buildUponDefaultConfig = true
        parallel = true
    }

    // Hilt 2.58 ships a kotlin-metadata-jvm that reads Kotlin metadata up to 2.3.0, while several
    // dependencies are built with Kotlin 2.4 and carry 2.4.0 metadata. Upgrading the reader on the
    // annotation-processor classpath is the remedy the error itself names.
    configurations.configureEach {
        // Hilt 2.58 declares kotlin-metadata-jvm 2.2.20, which reads metadata up to 2.3.0. Forcing the
        // newer reader across every configuration covers both KSP and the hiltJavaCompile task.
        resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension>("ktlint") {
        android.set(
            project.plugins.hasPlugin("com.android.application") ||
                project.plugins.hasPlugin("com.android.library"),
        )
    }
}
