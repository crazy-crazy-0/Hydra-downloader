# ADR-004: Preferences DataStore instead of Proto DataStore

**Status:** accepted (deviation from §56)

## Context

§56 specifies a Proto DataStore `Settings` message. Proto DataStore needs the protobuf Gradle
plugin, a `.proto` schema and a generated serializer.

## Decision

Use Preferences DataStore behind the same `SettingsRepository` interface, with every key named in
`SettingsKeys` and every value coerced to a valid range on read.

## Consequences

- No protobuf toolchain in the build, which keeps the first buildable commit small.
- The schema is not type-checked by the compiler; `SettingsRepositoryImpl.toSettings` is the single
  place that validates it, and invalid values fall back to `HydraSettings()` defaults.
- Migrating to Proto later touches only `core:data`.
