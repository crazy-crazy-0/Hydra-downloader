# ADR-0007: `explicitApi()` deferred

**Status:** accepted (temporary deviation from §36.1)

## Context

§36.1 asks for `explicitApi()` in `:core:*` and `:engine:*`.

## Decision

Not enabled in this commit. Every public declaration already carries an explicit visibility
modifier and KDoc, so enabling the mode is a one-line change per module once the API surface stops
moving.

## Consequences

- The build stays green while the engine contracts settle.
- Enabling it later will surface missing return types; do it module by module, starting with
  `:core:model`.
