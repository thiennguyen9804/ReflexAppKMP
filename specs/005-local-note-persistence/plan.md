# Implementation Plan: Local Note Persistence

**Branch**: `master` | **Date**: 2026-12-06 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/005-local-note-persistence/spec.md`

## Summary

Add durable, offline note storage to the Android app using an app-private JSON
document, following the active MAUI app's repository behavior. Put the storage
adapter in a separate Kotlin Multiplatform module that implements the existing
Core-owned `NoteRepository` contract. The Android composition root supplies
the app's internal files directory; the Core and headless bridge remain
platform-independent. Atomic replacement, a persisted next-ID value, and
typed storage failures prevent partial writes, ID reuse, and success-shaped
fallbacks.

## Technical Context

| Item | Decision |
|------|----------|
| Language/Version | Kotlin Multiplatform using the repository-pinned Kotlin toolchain |
| Primary Dependencies | Existing `kotlinx-serialization-json`; add Okio for multiplatform file-system operations |
| Storage | `notes.json` in Android app-specific internal storage; document contains notes and the next generated ID |
| Testing | Kotlin tests for the persistence adapter and Core failure handling; existing TypeScript grey-box tests remain unchanged |
| Target Platform | Android app; adapter also compiles for JVM so its file behavior can be tested headlessly |
| Project Type | Kotlin Multiplatform multi-module mobile app with a JVM bridge and TypeScript behavioral tests |
| Performance Goals | Successful note changes are reflected in the app within 2 seconds under normal device operation |
| Constraints | Offline and app-private; no remote service or import from a separate MAUI installation; `:core` has no UI or file-system APIs |
| Scale/Scope | Single-user note collection with no specified item cap; retain the existing full-list and newest-first behavior |

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Notes |
|-----------|--------|-------|
| I. KMP Module Split & Headless Core | PASS | File operations live in `:persistence`; the Core contract and typed error remain platform-independent. The Android app injects the adapter into the app root. |
| II. Strict Elm-Style ViewModels | PASS | Existing screen ViewModels handle typed storage failures through state messages/reducers; reducers remain pure. |
| III. Introspection Contract & Tree Resolution | PASS | Existing actions and node names remain unchanged; storage errors are visible in serialized screen state. |
| IV. Headless JVM Bridge | PASS | `:jvm-bridge` continues to use `InMemoryNoteRepository` and retains its NDJSON protocol. |
| V. Grey-Box Behavioral Testing & Definition of Done | PASS | Existing TypeScript journeys stay unchanged; adapter restart and failure behavior receives focused Kotlin tests. |

**Gate result: PASS** — no constitutional violations or unresolved design
questions.

## Project Structure

### Documentation (this feature)

```text
specs/005-local-note-persistence/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── local-note-storage.md
└── checklists/
    └── requirements.md
```

### Source Code (repository root)

```text
├── libs.versions.toml
├── project.yaml
├── persistence/
│   ├── module.yaml
│   ├── src/JsonFileNoteRepository.kt
│   └── test/JsonFileNoteRepositoryTest.kt
├── core/
│   ├── module.yaml
│   ├── src/
│   │   ├── repository/NoteRepository.kt
│   │   ├── repository/NoteStorageException.kt
│   │   └── vm/
│   │       ├── NotesListViewModel.kt
│   │       └── NoteDetailViewModel.kt
│   └── test/vm/NoteStorageFailureTest.kt
├── shared/
│   ├── module.yaml
│   └── src/
│       ├── App.kt
│       ├── NoteAppViewModel.kt
│       └── ui/NotesListScreen.kt
├── androidApp/
│   ├── module.yaml
│   └── src/MainActivity.kt
├── jvm-bridge/                 # Remains wired to in-memory fixture
└── tests/note-app.test.ts      # Existing grey-box journeys remain unchanged
```

**Structure Decision**: Add `:persistence` as a small KMP library depending
on `:core`, targeting Android and JVM. Its shared adapter uses Okio and the
existing JSON dependency; the Android app provides its private files path.
Core owns the repository interface and user-visible storage error contract.
The app's ViewModel receives an injected repository, while previews and the
headless bridge continue using in-memory repositories.

## Implementation Phases

### Phase 1 — Define storage failure behavior in Core

- Add a Core-owned `NoteStorageException` that does not expose file-system or
  serialization library types.
- Catch only this expected storage exception at repository call sites.
- If loading an existing note fails, remain on the list and expose the storage
  error rather than navigating into an empty editor.
- Keep the editor open with its title and body intact when save or delete
  fails; set a visible error message instead of navigating as if successful.
- On list-read failure, expose the error and ensure the UI does not render the
  ordinary empty-list message. Keep all existing actions available.

### Phase 2 — Implement the local persistence adapter

- Register `:persistence` in `project.yaml`; add a compatible Okio KMP version
  to `libs.versions.toml`; make the module depend on `:core`, Okio, and the
  existing JSON library.
- Store the note collection and next generated ID in one document. On a
  missing document, initialize an empty collection; on malformed or unreadable
  data, throw `NoteStorageException` rather than returning an empty list.
- Preserve `NoteRepository` semantics: create sequential unique IDs, update
  timestamps on save, sort newest first, upsert saved notes, and report
  whether deletion found a note.
- Write a complete temporary document in the same directory and atomically
  replace the active document before updating the repository's in-memory
  snapshot. Translate expected I/O and JSON decoding failures to
  `NoteStorageException`.

### Phase 3 — Inject production storage into the Android app

- Supply the app-specific internal files directory from the Android host and
  inject `JsonFileNoteRepository` into the app ViewModel.
- Add the direct `:persistence` dependency to `androidApp/module.yaml`.
- Keep `:core` free of Android, Compose, and Okio imports.
- Keep the default preview/test setup and `:jvm-bridge` on
  `InMemoryNoteRepository`; do not change the NDJSON protocol.

### Phase 4 — Verify persistence, failure behavior, and regressions

- Test repository CRUD, newest-first ordering, ID continuity after deletion,
  state after at least 10 repository recreations, corrupt data, and failed
  writes using an injected file-system failure.
- Test that Core ViewModels expose storage errors and preserve editor content
  without reporting success.
- Run existing `node tests/note-app.test.ts`, build `androidApp`, and manually
  verify save/reopen/delete while offline on an Android device or emulator.

## Post-Design Constitution Check

| Principle | Status | Design evidence |
|-----------|--------|-----------------|
| I. KMP Module Split & Headless Core | PASS | Storage adapter is isolated in `:persistence`; app-private path is injected; Core remains headless. |
| II. Strict Elm-Style ViewModels | PASS | Storage results/errors update immutable screen state through the existing reducer flow. |
| III. Introspection Contract & Tree Resolution | PASS | Error state is serialized; node/action contracts and navigation resolution are unchanged. |
| IV. Headless JVM Bridge | PASS | Bridge retains the deterministic in-memory fixture and JSON-lines behavior. |
| V. Grey-Box Behavioral Testing & Definition of Done | PASS | Existing journeys remain the shared behavioral contract; separate focused tests cover file restart and failure semantics. |

**Post-design gate: PASS.**

## Complexity Tracking

No constitutional violations. The separate adapter module isolates file I/O
from the headless Core and makes restart behavior independently testable.
