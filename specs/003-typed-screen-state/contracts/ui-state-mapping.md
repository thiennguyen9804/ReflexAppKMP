# UI State Mapping Contract

**Feature:** 003-typed-screen-state
**Direction:** `:core` introspection `JsonObject` → `shared` UI state data class

---

## Overview

This contract defines the exact mapping between the JSON state produced by `:core`'s introspection layer and the typed Kotlin data classes used by the Compose screens in `shared`. The `:core` side of this contract is **read-only** — this feature introduces no changes to `:core`.

---

## Screen: NotesList

### Source (`:core` output)

Produced by `NotesListViewModel.introspect().state`:

```json
{
  "notes": [
    {
      "id": "note-1",
      "title": "My Note",
      "preview": "First 80 chars of body...",
      "updatedAt": 1700000001000
    }
  ],
  "isEmpty": false,
  "errorMessage": null
}
```

### Target (`shared` UI state)

```kotlin
NotesListUiState(
    notes = listOf(
        NoteSummaryUi(
            id = "note-1",
            title = "My Note",
            preview = "First 80 chars of body...",
            updatedAt = 1700000001000L
        )
    ),
    isEmpty = false,
    errorMessage = null
)
```

### Field Mapping Table

| JSON key | JSON type | Kotlin field | Kotlin type | Null handling |
|----------|-----------|-------------|-------------|---------------|
| `"notes"` | `JsonArray` | `notes` | `List<NoteSummaryUi>` | Missing → `emptyList()` |
| `"notes[*].id"` | `JsonPrimitive(String)` | `NoteSummaryUi.id` | `String` | Missing → `""` |
| `"notes[*].title"` | `JsonPrimitive(String)` | `NoteSummaryUi.title` | `String` | Missing → `""` |
| `"notes[*].preview"` | `JsonPrimitive(String)` | `NoteSummaryUi.preview` | `String` | Missing → `""` |
| `"notes[*].updatedAt"` | `JsonPrimitive(Long)` | `NoteSummaryUi.updatedAt` | `Long` | Missing → `0L` |
| `"isEmpty"` | `JsonPrimitive(Boolean)` | `isEmpty` | `Boolean` | Missing → `true` |
| `"errorMessage"` | `JsonPrimitive(String)` or `JsonNull` | `errorMessage` | `String?` | `JsonNull` → `null` |

---

## Screen: NoteDetail

### Source (`:core` output)

Produced by `NoteDetailViewModel.introspect().state`:

```json
{
  "noteId": null,
  "title": "",
  "body": "",
  "hasUnsavedChanges": false,
  "isNewNote": true,
  "errorMessage": null
}
```

### Target (`shared` UI state)

```kotlin
NoteDetailUiState(
    noteId = null,
    title = "",
    body = "",
    hasUnsavedChanges = false,
    isNewNote = true,
    errorMessage = null
)
```

### Field Mapping Table

| JSON key | JSON type | Kotlin field | Kotlin type | Null handling |
|----------|-----------|-------------|-------------|---------------|
| `"noteId"` | `JsonPrimitive(String)` or `JsonNull` | `noteId` | `String?` | `JsonNull` → `null` |
| `"title"` | `JsonPrimitive(String)` | `title` | `String` | Missing → `""` |
| `"body"` | `JsonPrimitive(String)` | `body` | `String` | Missing → `""` |
| `"hasUnsavedChanges"` | `JsonPrimitive(Boolean)` | `hasUnsavedChanges` | `Boolean` | Missing → `false` |
| `"isNewNote"` | `JsonPrimitive(Boolean)` | `isNewNote` | `Boolean` | Missing → `true` |
| `"errorMessage"` | `JsonPrimitive(String)` or `JsonNull` | `errorMessage` | `String?` | `JsonNull` → `null` |

---

## Compose Screen Signatures (after this feature)

```kotlin
// NotesListScreen.kt
@Composable
fun NotesListScreen(
    state: NotesListUiState,
    onCreateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
)

// NoteDetailScreen.kt
@Composable
fun NoteDetailScreen(
    state: NoteDetailUiState,
    onUpdateTitle: (String) -> Unit,
    onUpdateBody: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
)
```

---

## Invariants

1. The `:core` introspection `JsonObject` schema never changes as a result of this feature.
2. All mapping logic is in `UiState.kt` only — screens contain zero JSON parsing.
3. `App.kt` calls `UiState.from(json)` before passing state to screens.
4. The grey-box tests interact exclusively with `:core` via NDJSON and are unaffected.
