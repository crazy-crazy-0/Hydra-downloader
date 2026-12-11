# ADR-0006: Demo mode and the in-memory resolve cache

**Status:** accepted · §80.9 (safest, most reversible option)

## Context

The app must run before an engine package has been installed, and a fresh checkout has no yt-dlp in
`filesDir/engines/`.

## Decision

`HydraSettings.demoMode` defaults to **true**. In demo mode `YtDlpMediaRepository` returns
`DemoCatalog` metadata and `DownloadEngine` simulates progress; both bypass the interpreter
entirely. The user turns it off in Settings → Advanced.

The resolve cache is a bounded in-memory LRU (32 entries, 10 minutes). The Room `resolve_cache` table
exists and is unused until the engine milestone writes `infoPath` files.

## Consequences

- A new install is usable immediately, and the UI can be reviewed without a 60 MB engine download.
- Demo data is visibly labelled ("(demo)"), so nobody mistakes it for a real download.
- Turning demo mode off with no engine installed produces `ENGINE_INCOMPATIBLE`, whose action is
  *Update engine* — the intended path.
