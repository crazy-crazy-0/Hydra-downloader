# Hydra Downloader

Native Android media downloader. yt-dlp runs inside an embedded CPython interpreter on the device,
FFmpeg and aria2 ship as native executables, and there is no backend of any kind.

This repository is the implementation of `Hydra Downloader — Software Design Document v1.0`
(sections referenced as §n throughout the code).

## Build

```bash
# JDK 17 and the Android SDK (compileSdk 36) are required.
# The Gradle wrapper JAR is not committed; generate it once:
gradle wrapper --gradle-version 8.13

./gradlew assembleFullDebug
./gradlew ktlintCheck detekt testDebugUnitTest
```

`full` and `store` are the two distribution flavours (§5): `full` allows every engine module to be
updated from the Update Center, `store` restricts updates to signed manifests.

Chaquopy needs a local CPython **3.11** only if you add build-time pip packages
(`chaquopy.defaultConfig.buildPython`). The default build ships no pip packages: yt-dlp is installed
into `filesDir/engines/` at runtime by the Update Center (§37).

## Install a debug build

```bash
adb install -r app-full-debug.apk     # or copy it to the device and tap it
```

CI publishes the APK three ways: as the `hydra-debug-apk` artifact on every run, as a rolling
[`latest` pre-release](https://github.com/crazy-crazy-0/Hydra-downloader/releases/tag/latest)
refreshed on every green push to `main`, and as a versioned pre-release whenever a `v*` tag is pushed
(`git tag v1.0.0 && git push origin v1.0.0`). It is debug-signed by AGP, ~67 MB because it carries CPython and
three ABIs, and it starts in demo mode so the UI works before yt-dlp is installed.

## Module map

| Module | Contents |
| --- | --- |
| `:app` | Application, single activity, NavHost, manifest, resources |
| `:core:common` | Dispatchers, clock, filename sanitiser |
| `:core:model` | Domain models, `HydraResult`, error taxonomy |
| `:core:domain` | Repository interfaces, use cases |
| `:core:database` | Room entities, DAOs, `HydraDatabase` |
| `:core:data` | Repository implementations, DataStore, cookie vault, DI |
| `:core:designsystem` | Theme, tokens, reusable components |
| `:core:ui` | Formatters, shared composables, `MviViewModel` |
| `:core:testing` | Fakes, `MainDispatcherRule`, fixtures |
| `:engine:python` | `PythonHost`, `PythonBridge`, `hydra_bridge` Python sources |
| `:engine:ytdlp` | Metadata adapter, yt-dlp option mapping, error classifier |
| `:engine:ffmpeg` | Process runner and command builders |
| `:engine:aria2` | Daemon runner and loopback JSON-RPC client |
| `:engine:updater` | Manifest, integrity checks, install, rollback |
| `:service:download` | Foreground service, queue manager, notifications, workers |
| `:feature:*` | Home, Preview, Queue, History, Settings, Updates, Diagnostics |

## What runs today, and what is stubbed

Working end to end in the skeleton:

- Intake → resolve → preview → enqueue → queue → simulated progress → history-ready state.
- Room-backed queue and settings, DataStore preferences, encrypted cookie vault (AES-256-GCM in the
  Android Keystore), MediaStore publishing, FTS4 history mirror.
- All eight screens with real ViewModels, unidirectional state and one-shot effects.
- Foreground service with the five notification channels, boot/timeout recovery workers, cleanup
  worker.

Deliberately stubbed, each with an ADR:

- **Demo mode is on by default.** `YtDlpMediaRepository` serves `DemoCatalog` and `DownloadEngine`
  simulates progress, so the app is usable before an engine package is installed. Turn it off in
  Settings → Advanced once yt-dlp is installed.
- **Resolve cache is in memory**, not in the `resolve_cache` table (ADR-0006).
- **Preview route is keyed by URL**, not by a persisted request id (ADR-0005).
- **Trim range UI** persists values but the FFmpeg range slider lands with the media milestone.
- **Cookie import** has the vault and parser; the SAF picker and WebView login are not wired.
- **Update manifest URL** points at a placeholder host (`hydra-updates.invalid`).
- `explicitApi()` is not enabled yet (ADR-0007).

## What the owner must supply

- `gradle-wrapper.jar` (or open the project in Android Studio once).
- A real signed engine manifest host and its pinned RSA public key.
- Play Store release work — signing, AAB, store listing, policy declarations — is not part of this
  repository.

## Legal

Hydra does not circumvent DRM. Users are responsible for complying with copyright law and with the
terms of service of the sites they download from.
