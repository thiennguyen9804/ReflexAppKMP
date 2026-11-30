# Implementation Plan: Android Note App UI Shell

**Branch**: `main` | **Date**: 2026-11-29 | **Spec**: [spec.md](file:///c:/Users/thienhnnguyen/Downloads/code/reflex_repo/ReflexAppKMP/specs/002-android-note-app/spec.md)
**Input**: Feature specification from `specs/002-android-note-app/spec.md`

## Summary

Implement the Android Note App UI shell in `shared/` and `androidApp/` using Jetpack Compose Material 3, strictly observing `:core` (`AppNavigator`, `NotesListViewModel`, `NoteDetailViewModel`) and forwarding all user interactions as `:core` actions with zero business logic in UI views.

## Technical Context

**Language/Version**: Kotlin + Jetpack Compose Multiplatform (Amper build system)
**Primary Dependencies**: `:core`, Compose Material 3 (`material3`, `ui`, `foundation`, `runtime`), `androidx-activity-compose`
**Storage**: `InMemoryNoteRepository` from `:core` injected at `App()` root
**Testing**: `.\kotlin.bat build -m androidApp` for Android compilation; existing `tests/note-app.test.ts` for `:core` behavioral verification
**Target Platform**: Android (`androidApp` + `shared`)
**Constraints**: Zero business logic or state mutation in Compose views; zero UI imports in `:core`

## Constitution Check

- **I. KMP Module Split & Headless Core**: PASS — `:core` remains untouched and free of UI imports; `shared` depends on `../core` and renders UI.
- **II. Strict Elm-Style ViewModels**: PASS — Compose screens only read `NotesListState` / `NoteDetailState` (via `AppNavigator.introspect()` or typed state) and dispatch `NotesListAction` / `NoteDetailAction` / `goBack`.
- **III. Introspection Contract & Tree Resolution**: PASS — UI observes the focused node from `AppNavigator` and dispatches actions through it.
- **IV. Headless JVM Bridge**: PASS — Unchanged and continues to work.
- **V. Grey-Box Behavioral Testing & Definition of Done**: PASS — Existing TypeScript grey-box tests remain passing.

## Project Structure

### Source Code (repository root)

```text
shared/
├── module.yaml                      # Add ../core dependency
└── src/
    ├── App.kt                       # Root composable hosting AppNavigator + state tick
    └── ui/
        ├── NotesListScreen.kt       # Material 3 Notes List screen
        └── NoteDetailScreen.kt      # Material 3 Note Detail/Editor screen + BackHandler
androidApp/
└── src/
    └── MainActivity.kt              # Hosts App()
```

## Complexity Tracking

No constitutional violations.
