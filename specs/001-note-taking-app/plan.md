# Implementation Plan: Note-Taking App (2-Screen)

**Branch**: `main` | **Date**: 2026-11-29 | **Spec**: [spec.md](file:///c:/Users/thienhnnguyen/Downloads/code/reflex_repo/ReflexAppKMP/specs/001-note-taking-app/spec.md)
**Input**: Feature specification from `specs/001-note-taking-app/spec.md`

## Summary

Implement a 2-screen Kotlin Multiplatform (KMP) Note-Taking app (**Notes List** and **Note Detail/Editor**) following the **Reflex Architecture**:
- Pure headless `:core` KMP module (`src`) with zero UI imports, Elm-style ViewModels, Navigator, and JSON Introspection Nodes.
- Lightweight JVM CLI bridge (`:jvm-bridge` or `jvm/app` Amper module) exposing `:core` with in-memory fixtures over `stdin`/`stdout` NDJSON (`ls` and `do`).
- Shared TypeScript `reflex-cli` and grey-box behavioral test suite verifying all user journeys headlessly without emulators or simulators.

## Technical Context

**Language/Version**: Kotlin Multiplatform (Amper build system) + TypeScript (Node.js / Bun)
**Primary Dependencies**: `kotlinx-serialization-json` (for NDJSON & Introspection serialization), `kotlinx-coroutines-core` (if async/flow needed), Node.js/Bun for `reflex-cli` & grey-box tests
**Storage**: `NoteRepository` interface in `:core` with `InMemoryNoteRepository` fixture (starts with 0 notes)
**Testing**: TypeScript grey-box behavioral test suite driving the headless JVM bridge via `reflex-cli` (`stdin`/`stdout` NDJSON)
**Target Platform**: Headless JVM (`jvmMain` / `jvm/app`) for `:core` & bridge; Android/iOS UI shells remain thin observers
**Project Type**: KMP Multi-module (Amper) + TypeScript test harness
**Performance Goals**: Headless behavioral test suite completes in < 5 seconds
**Constraints**: Zero UI imports (`Compose`, `UIKit`, `SwiftUI`, `android.*`) in `:core`; strict zero-network guard in behavioral tests

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. KMP Module Split & Headless Core**: PASS — `:core` module will contain only pure Kotlin business logic, navigation, ViewModels, and Introspection Nodes with zero UI imports, compiling on `jvm`.
- **II. Strict Elm-Style ViewModels**: PASS — `NotesListViewModel` and `NoteDetailViewModel` will each define immutable `State`, public `Action`, internal `Message`, and pure `update(state, message)`.
- **III. Introspection Contract & Tree Resolution**: PASS — Navigator and ViewModels expose `{ name, state, actions }` with no conditional guards hiding actions; commands resolve to deepest focused child with downward container action propagation (`goBack`).
- **IV. Headless JVM Bridge**: PASS — JVM CLI entrypoint reads `ls` and `do` NDJSON from `stdin` and writes responses to `stdout`.
- **V. Grey-Box Behavioral Testing & Definition of Done**: PASS — TypeScript grey-box tests drive the real `:core` tree with `InMemoryNoteRepository` (0 initial notes) and zero-network guard.

## Project Structure

### Documentation (this feature)

```text
specs/001-note-taking-app/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── introspection-ndjson.md
└── checklists/
    └── requirements.md
```

### Source Code (repository root)

```text
project.yaml                  # Register :core and :jvm-bridge modules
core/
├── module.yaml               # KMP lib (jvm, android, ios*) with kotlinx-serialization-json
└── src/
    ├── model/Note.kt
    ├── repository/NoteRepository.kt
    ├── repository/InMemoryNoteRepository.kt
    ├── introspection/IntrospectionNode.kt
    ├── navigation/AppNavigator.kt
    ├── vm/NotesListViewModel.kt
    └── vm/NoteDetailViewModel.kt
jvm-bridge/
├── module.yaml               # jvm/app depending on :core
└── src/
    └── Main.kt               # stdin/stdout NDJSON loop (ls, do)
tests/
├── reflex-cli.ts             # Shared TypeScript ReflexBridge + CLI
└── note-app.test.ts          # Grey-box behavioral tests for US1, US2, US3 & edge cases
```

**Structure Decision**: Add `:core` and `:jvm-bridge` as Amper modules in `project.yaml` alongside existing `androidApp` and `shared`, keeping `:core` 100% free of UI dependencies.

## Complexity Tracking

No constitutional violations.
