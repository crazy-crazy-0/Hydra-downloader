# ADR-002: Build toolchain versions

**Status:** accepted · TR-01

## Decision

AGP 8.13.2, Gradle 8.13, Kotlin 2.4.21, KSP 2.3.15, Compose BOM 2026.12.00, Hilt 2.61,
Room 2.8.5, Chaquopy 17.2.0.

All versions were read from Google Maven, Maven Central and the Gradle Plugin Portal metadata on
2026-12-11, not from memory.

## Why not AGP 9.x

AGP 9.5 is current, but it changes the module DSL (built-in Kotlin support, new `android` block
semantics). Adopting it would rewrite every one of the 22 build files in the same change that
introduces the app, which is the wrong order for a first commit. AGP 8.13.2 supports compileSdk 36
and is inside Chaquopy 17.2's supported range (7.3–9.5).

## Consequences

- `compileSdk`/`targetSdk` are 36; API 37 needs AGP 9.x, so raising the SDK level means upgrading AGP
  first.
- KSP 2.3.x uses decoupled versioning; it is not pinned to the Kotlin version any more. If KSP ever
  rejects the Kotlin compiler version, the fix is a KSP bump, not a Kotlin downgrade.
