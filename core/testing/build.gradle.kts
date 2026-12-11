import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "app.hydra.core.testing"
    // SDK levels are pinned here rather than read from the catalog: a
    // `libs.versions.x.get().toInt()` chain trips ktlint's chain-method rule.
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        compose = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // JUnit and the test dispatcher are part of this library's public API: consuming modules
    // compile against MainDispatcherRule and the fakes.
    api(libs.kotlinx.coroutines.test)
    api(libs.junit)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.androidx.room.testing)
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
}
