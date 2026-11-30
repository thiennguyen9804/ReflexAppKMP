# Feature Specification: Typed Screen State

**Feature Directory:** `specs/003-typed-screen-state`
**Created:** 2026-11-30
**Status:** Draft

---

## Overview

Today every Compose screen in the `shared` module receives its UI state as a raw `JsonObject` and manually extracts fields by string key. This creates fragile, untyped bindings that bypass the compiler's safety guarantees. This feature replaces the `JsonObject` parameter on every screen with a **strongly-typed Kotlin data class** that mirrors the ViewModel's existing state model, while keeping all business logic unchanged inside `:core`.

---

## Problem Statement

Users (developers) of the UI layer currently have no compile-time safety when reading screen state. A misspelled key (`"tilte"` instead of `"title"`) compiles silently and produces a blank field at runtime. There is no auto-complete, no refactoring support, and no documentation of what fields a screen expects. This slows feature development and makes regressions harder to catch.

---

## User Scenarios & Testing

### US1 — Notes List renders with typed state

**Actor:** Developer composing `NotesListScreen`
**Flow:**
1. `NotesListScreen` accepts a `NotesListUiState` data class (not `JsonObject`).
2. `NotesListUiState` contains: `notes: List<NoteSummaryUi>`, `isEmpty: Boolean`, `errorMessage: String?`.
3. `NoteSummaryUi` contains: `id: String`, `title: String`, `preview: String`, `updatedAt: Long`.
4. The screen compiles and renders correctly with real data passed in.
5. A preview composable constructs a `NotesListUiState` instance directly without JSON.

**Acceptance criteria:**
- Compiler rejects any access to a non-existent field on `NotesListUiState`.
- Preview compiles and renders without JSON parsing code.

---

### US2 — Note Detail renders with typed state

**Actor:** Developer composing `NoteDetailScreen`
**Flow:**
1. `NoteDetailScreen` accepts a `NoteDetailUiState` data class (not `JsonObject`).
2. `NoteDetailUiState` contains: `noteId: String?`, `title: String`, `body: String`, `hasUnsavedChanges: Boolean`, `isNewNote: Boolean`, `errorMessage: String?`.
3. The screen compiles and renders correctly with a real `NoteDetailUiState` instance.
4. A preview composable constructs a `NoteDetailUiState` instance directly.

**Acceptance criteria:**
- Compiler rejects access to any non-existent field.
- No JSON parsing code remains inside the screen composable.

---

### US3 — App wiring layer converts core state to typed UI state

**Actor:** Developer reading `App.kt`
**Flow:**
1. `App.kt` calls `navigator.introspect()` as before, receiving a `JsonObject` state.
2. A thin mapping function converts the `JsonObject` to the appropriate typed state (`NotesListUiState` or `NoteDetailUiState`) based on the active screen name.
3. The typed state object is passed to the screen composable.
4. No JSON parsing logic exists inside the screen composables themselves.

**Acceptance criteria:**
- JSON-to-typed-state mapping is in one place (the wiring layer / `App.kt`), not scattered across composables.
- Screens have zero direct `JsonObject` or `jsonPrimitive` imports.

---

### US4 — Existing grey-box tests continue to pass

**Actor:** CI / developer running tests
**Flow:**
1. All five existing TypeScript grey-box behavioral tests run against the headless JVM bridge.
2. No test failures are introduced by this change.
3. The `:core` module is not modified at all.

**Acceptance criteria:**
- `node tests/note-app.test.ts` exits with code 0.
- `:core` source files remain unchanged.

---

## Functional Requirements

### FR1 — Typed state data classes in the `shared` module

Introduce a new file (e.g., `shared/src/ui/UiState.kt`) containing:
- `data class NoteSummaryUi(id, title, preview, updatedAt)`
- `data class NotesListUiState(notes, isEmpty, errorMessage)`
- `data class NoteDetailUiState(noteId, title, body, hasUnsavedChanges, isNewNote, errorMessage)`

These classes MUST live in the `shared` module (not `:core`), respecting the constitution's module boundary.

### FR2 — `NotesListScreen` signature update

`NotesListScreen`'s composable parameter changes from `state: JsonObject` to `state: NotesListUiState`. All internal field accesses use Kotlin property access, not string keys.

### FR3 — `NoteDetailScreen` signature update

`NoteDetailScreen`'s composable parameter changes from `state: JsonObject` to `state: NoteDetailUiState`. All internal field accesses use Kotlin property access, not string keys.

### FR4 — Mapping layer in `App.kt`

A pure mapping function converts the `JsonObject` returned by `navigator.introspect().state` into the appropriate typed state before passing it to the screen. This mapping function may live in `App.kt` or in `UiState.kt` as companion/extension functions.

### FR5 — No `:core` changes

The `:core` module (ViewModels, Navigator, Repository, Introspection) MUST remain completely unchanged. The Introspection Contract still returns `JsonObject`; the mapping to typed state is entirely a UI-layer concern.

### FR6 — Compose Previews updated

All existing `@Preview` composables are updated to construct typed state instances directly, removing any JSON construction code.

---

## Data Model

```
NotesListUiState
  ├── notes: List<NoteSummaryUi>
  │     ├── id: String
  │     ├── title: String
  │     ├── preview: String
  │     └── updatedAt: Long
  ├── isEmpty: Boolean
  └── errorMessage: String?

NoteDetailUiState
  ├── noteId: String?
  ├── title: String
  ├── body: String
  ├── hasUnsavedChanges: Boolean
  ├── isNewNote: Boolean
  └── errorMessage: String?
```

---

## Success Criteria

1. **Zero JSON parsing in screens:** No `jsonPrimitive`, `jsonArray`, `jsonObject`, or `booleanOrNull` imports remain inside `NotesListScreen.kt` or `NoteDetailScreen.kt`.
2. **Full compile-time safety:** Misspelled field names are caught by the compiler, not at runtime.
3. **Green build:** `.\kotlin.bat build -m androidApp` exits with code 0 after the change.
4. **Grey-box tests unchanged and passing:** All five TypeScript behavioral tests pass without modification.
5. **No `:core` files modified:** A diff of the `:core` module shows zero changed lines.

---

## Assumptions

- The existing `JsonObject` introspection state from `:core` is the source of truth; the UI layer maps from it.
- Mapping is intentionally one-way (core → UI state); the screens never write back to `JsonObject`.
- `Long` is acceptable for `updatedAt` in `NoteSummaryUi`; no date-formatting requirement is in scope here.
- No persistence or network calls are introduced by this feature.
- The `shared` module's `module.yaml` dependencies remain unchanged.

---

## Out of Scope

- Changes to `:core` ViewModels or the Introspection Contract.
- Adding new screens or navigation routes.
- Persistence or network layers.
- iOS/SwiftUI UI layer changes.
- Formatting or displaying `updatedAt` as a human-readable date.
