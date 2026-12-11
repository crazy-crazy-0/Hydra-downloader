# ADR-0005: Preview is keyed by URL, not by request id

**Status:** accepted (deviation from §21)

## Context

§21 lists `preview/{requestId}`. §24.2 and §80.8 say the job row is created when the user confirms
the download on Preview — there is no request id to navigate with before that.

## Decision

`PreviewRoute(url: String)`. Preview resolves the URL again (the resolve cache makes it free) and
enqueues on Download.

## Consequences

- Nothing is persisted for a preview the user abandons.
- A process death on Preview restores the URL from the nav arguments and re-resolves.
- If previews ever become expensive, the route becomes a short-lived cache key instead of the URL.
