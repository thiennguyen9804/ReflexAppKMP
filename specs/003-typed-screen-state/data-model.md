# Data Model: Typed Screen State

**Feature:** 003-typed-screen-state
**Module:** `shared` (`shared/src/ui/UiState.kt`)
**Date:** 2026-11-30

---

## Overview

This feature introduces two typed UI state data classes and one nested item class into the `shared` module. These classes are **UI-layer models only** — they are not core domain entities and contain no business logic.

---

## Entities

### `NoteSummaryUi`

Represents a single note as displayed in the Notes List screen.

| Field | Type | Source (`:core` JSON key) | Notes |
|-------|------|--------------------------|-------|
| `id` | `String` | `"id"` | Unique note identifier |
| `title` | `String` | `"title"` | Display title |
| `preview` | `String` | `"preview"` | First 80 chars of body |
| `updatedAt` | `Long` | `"updatedAt"` | Epoch ms, not formatted |

```
data class NoteSummaryUi(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long,
)
```

---

### `NotesListUiState`

Represents the full state of the Notes List screen.

| Field | Type | Source (`:core` JSON key) | Default | Notes |
|-------|------|--------------------------|---------|-------|
| `notes` | `List<NoteSummaryUi>` | `"notes"` (array) | `emptyList()` | Ordered by `updatedAt` descending |
| `isEmpty` | `Boolean` | `"isEmpty"` | `true` | Computed by `:core`, not re-derived |
| `errorMessage` | `String?` | `"errorMessage"` | `null` | `null` when no error |

```
data class NotesListUiState(
    val notes: List<NoteSummaryUi> = emptyList(),
    val isEmpty: Boolean = true,
    val errorMessage: String? = null,
) {
    companion object {
        fun from(json: JsonObject): NotesListUiState { ... }
    }
}
```

**Factory contract:** `NotesListUiState.from(json)` reads from the `JsonObject` produced by `NotesListViewModel.introspect().state`.

---

### `NoteDetailUiState`

Represents the full state of the Note Detail / Editor screen.

| Field | Type | Source (`:core` JSON key) | Default | Notes |
|-------|------|--------------------------|---------|-------|
| `noteId` | `String?` | `"noteId"` | `null` | `null` = new note |
| `title` | `String` | `"title"` | `""` | Editable by user |
| `body` | `String` | `"body"` | `""` | Editable by user |
| `hasUnsavedChanges` | `Boolean` | `"hasUnsavedChanges"` | `false` | True after first edit |
| `isNewNote` | `Boolean` | `"isNewNote"` | `true` | Drives AppBar title |
| `errorMessage` | `String?` | `"errorMessage"` | `null` | `null` when no error |

```
data class NoteDetailUiState(
    val noteId: String? = null,
    val title: String = "",
    val body: String = "",
    val hasUnsavedChanges: Boolean = false,
    val isNewNote: Boolean = true,
    val errorMessage: String? = null,
) {
    companion object {
        fun from(json: JsonObject): NoteDetailUiState { ... }
    }
}
```

**Factory contract:** `NoteDetailUiState.from(json)` reads from the `JsonObject` produced by `NoteDetailViewModel.introspect().state`.

---

## Entity Relationships

```
App.kt (wiring)
  │
  ├── navigator.introspect().state: JsonObject   ← from :core (unchanged)
  │
  ├── NotesListUiState.from(json)   ──→  NotesListUiState
  │                                          └── List<NoteSummaryUi>
  │
  └── NoteDetailUiState.from(json)  ──→  NoteDetailUiState
```

---

## Validation Rules

| Rule | Applies to | Description |
|------|-----------|-------------|
| Missing `"id"` defaults to `""` | `NoteSummaryUi` | Defensive; `:core` always populates this |
| Missing boolean defaults to `false`/`true` per field | Both states | Matches `:core` initial values |
| JSON `null` for `errorMessage` → Kotlin `null` | Both states | `JsonNull` check required in mapper |
| JSON `null` for `noteId` → Kotlin `null` | `NoteDetailUiState` | `JsonNull` check required in mapper |

---

## State Transitions (UI Layer)

The UI state classes are **immutable snapshots**. No transitions occur inside them. Transitions happen in `:core`'s reducer; the UI layer receives a new snapshot on each `navigator.dispatch(...)` call.

```
User action → App.dispatch() → navigator.dispatch() → version++ → 
  navigator.introspect().state (new JsonObject) → UiState.from(json) → 
  new typed state → recomposition
```
