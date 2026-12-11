# ADR-001: Embed CPython with Chaquopy

**Status:** accepted · §37

## Context

yt-dlp is Python. It changes weekly; the app must not need a release every time a site changes.

## Decision

Embed CPython 3.11 through the Chaquopy Gradle plugin (17.2.0), in-process, and keep the yt-dlp
package **outside** the APK in `filesDir/engines/python-libs/ytdlp/<version>`, so the Update Center
can replace it without an app update.

## Consequences

- Chaquopy is not free for commercial distribution: the licence is the owner's call before release.
- `minSdk` 24 is Chaquopy's floor; the app targets 26.
- `:engine:python` is the only module allowed to reference `com.chaquo.python`, enforced by a
  Konsist test.
- `PythonHost` can later move to a `:python` process behind the same `PythonBridge` interface
  (§38.4) without touching callers.
