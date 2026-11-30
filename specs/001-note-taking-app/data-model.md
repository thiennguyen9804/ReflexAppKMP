# Data Model: Note-Taking App (2-Screen)

## Entities

### `Note`
- `id: String` — Unique identifier (e.g., `"note-1"`, `"note-2"` via deterministic ID generator in fixture)
- `title: String` — Note title
- `body: String` — Plaintext note content
- `updatedAt: Long` — Epoch milliseconds from injected `Clock` interface

## ViewModel States & Actions

### 1. `NotesListViewModel` (`name = "NotesList"`)
- **State (`NotesListState`)**:
  - `notes: List<NoteSummary>` (each with `id`, `title`, `preview`, `updatedAt`) ordered by `updatedAt` descending
  - `isEmpty: Boolean`
  - `errorMessage: String?`
- **Actions (`NotesListAction`)**:
  - `CreateNote` (`schema: null`) — Navigates to `NoteDetail` with a blank new note
  - `OpenNote(noteId: String)` (`schema: { "noteId": "string" }`) — Navigates to `NoteDetail` for `noteId`
  - `DeleteNote(noteId: String)` (`schema: { "noteId": "string" }`) — Deletes `noteId` from repository and refreshes list

### 2. `NoteDetailViewModel` (`name = "NoteDetail"`)
- **State (`NoteDetailState`)**:
  - `noteId: String?` (`null` for new note)
  - `title: String`
  - `body: String`
  - `hasUnsavedChanges: Boolean`
  - `isNewNote: Boolean`
  - `errorMessage: String?`
- **Actions (`NoteDetailAction`)**:
  - `UpdateTitle(title: String)` (`schema: { "title": "string" }`)
  - `UpdateBody(body: String)` (`schema: { "body": "string" }`)
  - `Save` (`schema: null`) — If both `title` and `body` are blank, sets `errorMessage` and stays; if `title` is blank and `body` is non-blank, defaults `title` to `"Untitled"`; persists and navigates back to `NotesList`
  - `Delete` (`schema: null`) — Deletes existing note (no-op/error if new) and navigates back to `NotesList`
  - `goBack` (propagated from `AppNavigator`) — Discards unsaved changes and returns to `NotesList`
