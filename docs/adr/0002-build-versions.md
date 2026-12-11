# ADR-002: Build toolchain versions

**Status:** accepted · TR-01

## Decision

AGP 8.13.2, Gradle 8.13, Kotlin 2.3.21, KSP 2.3.15, Compose BOM 2026.12.00, Hilt 2.61,
Room 2.8.5, Chaquopy 17.2.0.

All versions were read from Google Maven, Maven Central and the Gradle Plugin Portal metadata on
2026-12-11, not from memory.

**Kotlin is pinned to 2.3.21 and the metadata reader is forced forward.** Hilt 2.58 ships a
`kotlin-metadata-jvm` that reads Kotlin metadata up to 2.3.0, but several dependencies are built with
Kotlin 2.4 and carry 2.4.0 metadata, which aborts the build with `Provided Metadata instance has
version 2.4.0, while maximum supported version is 2.3.0`. The root build forces
`org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0` onto every KSP processor classpath, which is the
remedy the error names.

**Hilt is pinned to 2.58, not 2.61.** Dagger 2.59 made AGP 9 a hard requirement of the Hilt Gradle
plugin; 2.59.1 turned that into the explicit check `The Hilt Android Gradle plugin is only compatible
with Android Gradle plugin (AGP) version 9.0.0 or higher`. 2.58 is the last release that accepts AGP
8.x, so AGP 8.13.2 and Hilt 2.58 ship together. Upgrading Hilt to 2.6x and AGP to 9.x must happen in
the same change.

**The AndroidX versions are the newest that still build against compileSdk 36.** Releases from
late 2026 (Compose UI 1.12+, Material3 1.5, core-ktx 1.19, lifecycle 2.11, navigation 2.10,
androidx.hilt 1.4, Coil 3.6+, OkHttp 5.5) declare `minCompileSdk=37` in their AAR metadata, and AGP
8.13 cannot compile against API 37. Each version here was chosen by reading that metadata, not by
guessing: Compose BOM 2026.06.01 (UI 1.11.4, Material3 1.4.0), core-ktx 1.18.0, lifecycle 2.10.0,
navigation 2.9.8, androidx.hilt 1.3.0, Coil 3.5.0, OkHttp 5.4.0.

## Why not AGP 9.x

AGP 9.5 is current, but it changes the module DSL (built-in Kotlin support, new `android` block
semantics) and is required by any AndroidX release from late 2026. Moving to it means upgrading
AGP, Gradle 9.6, Hilt 2.61 and the whole AndroidX set in one change. Adopting it would rewrite every one of the 22 build files in the same change that
introduces the app, which is the wrong order for a first commit. AGP 8.13.2 supports compileSdk 36
and is inside Chaquopy 17.2's supported range (7.3–9.5).

## Consequences

- `compileSdk`/`targetSdk` are 36; API 37 needs AGP 9.x, so raising the SDK level means upgrading AGP
  first.
- KSP 2.3.x uses decoupled versioning; it is not pinned to the Kotlin version any more. If KSP ever
  rejects the Kotlin compiler version, the fix is a KSP bump, not a Kotlin downgrade.
