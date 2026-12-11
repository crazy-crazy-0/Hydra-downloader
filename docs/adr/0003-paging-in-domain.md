# ADR-003: `PagingData` in the domain layer

**Status:** accepted · §34

## Context

§34 requires `HistoryRepository` to page over Room, and §17 requires the domain layer to have no
Android dependencies.

## Decision

`HistoryRepository.paged(filter): Flow<PagingData<HistoryItem>>`, with `androidx.paging:paging-common`
on the domain module's classpath.

## Consequences

- `paging-common` is a JVM library: no `android.*` import reaches the domain, so the architecture
  test still passes.
- The UI collects with `collectAsLazyPagingItems()` and never sees a Room entity.
