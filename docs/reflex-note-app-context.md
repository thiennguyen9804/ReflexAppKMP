# Reflex Note-Taking App — Cross-Framework AI Implementation & Test Context

> **Purpose:** This document gives an AI coding agent everything needed to re-implement the 2-screen Note-Taking application in **any target language or UI framework** (e.g., React/TypeScript, Flutter/Dart, Swift/SwiftUI, Rust, Python, Go) using the **Reflex Architecture**, and verify behavioral parity using the **exact same TypeScript grey-box test suite** (`tests/note-app.test.ts` + `tests/reflex-cli.ts`).

---

## 1. Core Philosophy & Rules ("Share the Test, Not the Code")

1. **Headless Core Module:** All business logic, navigation state, ViewModels, repositories, and introspection live in a pure headless core with **zero UI framework imports** (no `ReactDOM`, `Flutter Widgets`, `SwiftUI`, `UIKit`, `android.*`, etc.).
2. **Strict Elm-Style Unidirectional Data Flow:** Every screen is backed by a ViewModel with:
   - `State`: Immutable data representing everything visible on screen.
   - `Action`: Public intents dispatched by the UI or CLI via `send(action)`.
   - `Message`: Internal events merged with `Action`.
   - `update(state, message)`: Pure reducer function — the single place where state transitions occur.
3. **Introspection Contract:** Every Navigator and ViewModel implements `introspect()` and `dispatch(action, payload)`:
   - **Completeness:** Everything the user can see is serialized in `state`; every user-triggerable intent is listed in `actions`.
   - **No Logic in Nodes:** Never hide or disable actions conditionally inside `introspect()`. Always expose all screen actions; let `update` / `send` handle validation errors or no-ops.
   - **Tree Resolution:** Commands resolve to the **deepest focused child node** in the navigation tree. Container actions (like `goBack`) are appended/handled by the ancestor Navigator when a child screen is active.
4. **Thin, Dumb UI Layer:** Platform/framework UI views only observe typed `State` (mapped from the core or ViewModel) and dispatch `Action`s. Zero business logic or validation rules in UI components.
5. **Zero-Network Deterministic Testing:** Instantiate the real core tree with deterministic in-memory fixtures (`InMemoryNoteRepository`, `FakeClock`). Never mock internal ViewModels/reducers. Any outbound network request during tests must fail immediately.

---

## 2. Domain Model & Deterministic Fixtures

### `Note`
| Field | Type | Description |
|-------|------|-------------|
| `id` | `string` | Generated sequentially: `"note-1"`, `"note-2"`, ... |
| `title` | `string` | Note title |
| `body` | `string` | Note body text |
| `updatedAt` | `number` (64-bit int / epoch ms) | Timestamp from `Clock.now()` |

### `Clock` & `FakeClock`
- Interface: `now(): number` (epoch ms).
- `FakeClock`: Starts at `1_700_000_000_000`. Each call to `now()` increments by `1_000` and returns the new value.

### `NoteRepository` & `InMemoryNoteRepository`
- `getAll(): Note[]` — returns all notes sorted by `updatedAt` **descending**.
- `getById(id: string): Note | null` — returns matching note or `null`.
- `create(title: string, body: string): Note` — assigns `id = "note-${nextId++}"` (starting at `1`), `updatedAt = clock.now()`, stores and returns it.
- `save(note: Note): Note` — copies note with `updatedAt = clock.now()`, overwrites `notes[updated.id]`, returns updated note.
- `delete(id: string): boolean` — removes by `id`, returns `true` if existed, `false` otherwise.

---

## 3. Navigation & Screen Specifications

### `AppNavigator` (Root Introspection Node)
- Holds:
  - `listViewModel`: `NotesListViewModel` (always present)
  - `activeDetail`: `NoteDetailViewModel | null` (initially `null`)
- Navigation:
  - `pushDetail(noteId: string | null)`: creates `NoteDetailViewModel(repository, noteId, onNavigateBack = popDetail)` and sets `activeDetail`.
  - `popDetail()`: sets `activeDetail = null` and calls `listViewModel.refresh()`.
- `introspect()`:
  - If `activeDetail != null`: returns `activeDetail.introspect()` with `{ "name": "goBack", "schema": null }` appended to `actions`.
  - Else: returns `listViewModel.introspect()`.
- `dispatch(action, payload)`:
  - If `activeDetail != null`:
    - If `action == "goBack"`: calls `popDetail()`, returns `true`.
    - Else: delegates to `activeDetail.dispatch(action, payload)`.
  - Else: delegates to `listViewModel.dispatch(action, payload)`.

---

### Screen 1: `NotesList` (`NotesListViewModel`)

- **Node `name`:** `"NotesList"`
- **`state` JSON shape:**
  ```json
  {
    "notes": [
      {
        "id": "note-1",
        "title": "Groceries",
        "preview": "Milk, Eggs, Bread",
        "updatedAt": 1700000001000
      }
    ],
    "isEmpty": false,
    "errorMessage": null
  }
  ```
  - `preview`: `note.body.slice(0, 80)` (first 80 characters of `body`).
  - `isEmpty`: `notes.length === 0`.
  - `errorMessage`: `string | null` (initially `null`).
- **`actions` list:**
  - `{ "name": "CreateNote", "schema": null }`
  - `{ "name": "OpenNote", "schema": { "noteId": "string" } }`
  - `{ "name": "DeleteNote", "schema": { "noteId": "string" } }`
- **Behavior:**
  - Initializes by calling `refresh()` (`repository.getAll()`).
  - `CreateNote`: navigates to `NoteDetail` with `noteId = null`.
  - `OpenNote({ noteId })`: if `repository.getById(noteId) != null`, navigates to `NoteDetail(noteId)`; otherwise sets `errorMessage = "Note not found: ${noteId}"`. (If `noteId` missing from payload, `dispatch` returns `false`.)
  - `DeleteNote({ noteId })`: calls `repository.delete(noteId)`. If `true`, reloads `notes` (`errorMessage = null`); if `false`, sets `errorMessage = "Note not found: ${noteId}"`. (If `noteId` missing from payload, `dispatch` returns `false`.)

---

### Screen 2: `NoteDetail` (`NoteDetailViewModel`)

- **Node `name`:** `"NoteDetail"`
- **`state` JSON shape:**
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
  - When initialized with an existing `noteId` found in `repository`: `noteId = existing.id`, `title = existing.title`, `body = existing.body`, `hasUnsavedChanges = false`, `isNewNote = false`, `errorMessage = null`.
  - When initialized with `noteId = null` (or not found): `noteId = null`, `title = ""`, `body = ""`, `hasUnsavedChanges = false`, `isNewNote = true`, `errorMessage = null`.
- **`actions` list** (plus `goBack` lent by `AppNavigator`):
  - `{ "name": "UpdateTitle", "schema": { "title": "string" } }`
  - `{ "name": "UpdateBody", "schema": { "body": "string" } }`
  - `{ "name": "Save", "schema": null }`
  - `{ "name": "Delete", "schema": null }`
  - `{ "name": "goBack", "schema": null }` *(appended by `AppNavigator`)*
- **Behavior & Validation Rules:**
  - `UpdateTitle({ title })`: sets `title`, sets `hasUnsavedChanges = true`, clears `errorMessage = null`.
  - `UpdateBody({ body })`: sets `body`, sets `hasUnsavedChanges = true`, clears `errorMessage = null`.
  - `Save`:
    1. `trimmedTitle = state.title.trim()`, `trimmedBody = state.body.trim()`.
    2. **Empty-note block:** If both `trimmedTitle` and `trimmedBody` are empty → stay on `NoteDetail` and set `errorMessage = "Cannot save an empty note."`. Do NOT create/save or navigate back.
    3. **Default title:** `finalTitle = trimmedTitle.length > 0 ? trimmedTitle : "Untitled"`. (Note: `body` is saved as `state.body`, preserving original whitespace/content.)
    4. If `state.noteId == null` (or not found in repo): call `repository.create(finalTitle, state.body)`. Else call `repository.save(existing.copy(title = finalTitle, body = state.body))`.
    5. Call `onNavigateBack()` (pops `NoteDetail` and refreshes `NotesList`).
  - `Delete`: if `state.noteId != null`, call `repository.delete(state.noteId)`. Call `onNavigateBack()`.
  - `goBack`: handled by `AppNavigator` → pops `NoteDetail` without saving (discards unsaved changes) and refreshes `NotesList`.

---

## 4. Headless NDJSON Bridge Protocol (`stdin` / `stdout`)

Implement a lightweight CLI entrypoint in the target runtime that:
1. Instantiates `InMemoryNoteRepository(FakeClock())` and `AppNavigator(repository)`.
2. Reads `stdin` line-by-line (skipping blank lines) until EOF.
3. Parses each line as JSON and writes **exactly one** compact JSON line to `stdout`, followed by a newline and `flush()`.

### Request Schema (`tests/reflex-cli.ts` -> App)
- Inspect current screen:
  ```json
  {"cmd":"ls"}
  ```
- Dispatch action:
  ```json
  {"cmd":"do","action":"UpdateTitle","payload":{"title":"Groceries"}}
  ```
  (`payload` is optional / omitted when action takes no arguments.)

### Response Schema (App -> `tests/reflex-cli.ts`)
- Success (`ls` or handled `do`):
  ```json
  {"status":"ok","focusedNode":{"name":"NotesList","state":{"notes":[],"isEmpty":true,"errorMessage":null},"actions":[{"name":"CreateNote","schema":null},{"name":"OpenNote","schema":{"noteId":"string"}},{"name":"DeleteNote","schema":{"noteId":"string"}}]}}
  ```
- Error (unknown command, missing `action`, unhandled action returning `false`, or parse exception):
  ```json
  {"status":"error","error":"Unknown or invalid action 'Foo'"}
  ```

> **Note on stdout noise:** `tests/reflex-cli.ts` ignores lines that do not start with `{` (`if (!trimmed.startsWith("{")) return;`), and forwards `stderr` to the parent process. Still, keep `stdout` clean of non-JSON output if possible.

---

## 5. Connecting & Running `tests/note-app.test.ts`

`tests/note-app.test.ts` uses Node.js built-in test runner (`node:test`) and `tests/reflex-cli.ts` (`ReflexBridge`), spawning the headless bridge process **once** for the full integration suite (`before` / `after`).

### Required Changes to Target Another Framework
In `tests/note-app.test.ts`, only the spawn command (`BRIDGE_CMD` and `BRIDGE_ARGS`) needs to point to your new runtime's bridge entrypoint:

```ts
// Example: Node/TypeScript implementation
const BRIDGE_CMD = "node";
const BRIDGE_ARGS = ["dist/bridge.js"];

// Example: Python implementation
const BRIDGE_CMD = "python";
const BRIDGE_ARGS = ["bridge/main.py"];

// Example: Dart / Flutter headless core
const BRIDGE_CMD = "dart";
const BRIDGE_ARGS = ["run", "bin/bridge.dart"];

// Example: Go / Rust compiled binary
const BRIDGE_CMD = "./target/release/note-bridge";
const BRIDGE_ARGS = [];
```

**Do NOT modify any of the 5 sequential integration steps or assertions in `tests/note-app.test.ts`:**
1. `US1: launches on empty NotesList` — `ls()` returns `name: "NotesList"`, `isEmpty: true`, `notes: []`.
2. `US2: creates, edits, saves a note, and returns to NotesList` — `CreateNote` → `UpdateTitle("Groceries")` (`hasUnsavedChanges: true`) → `UpdateBody("Milk, Eggs, Bread")` → `Save` returns to `NotesList` with 1 note (`title: "Groceries"`, `preview: "Milk, Eggs, Bread"`).
3. `Edge Case: blocks saving completely empty note, and defaults empty title to 'Untitled' when body is non-empty` — `Save` on empty note stays on `NoteDetail` with truthy `errorMessage`; then `UpdateBody("Quick thought")` → `Save` returns to `NotesList` with 2 notes, newest `title: "Untitled"`.
4. `US2: goBack discards unsaved changes` — `CreateNote` → `UpdateTitle("Draft")` → `goBack` returns to `NotesList` with `notes.length === 2` (`"Draft"` not saved).
5. `US3 & US1: deletes notes from NoteDetail and from NotesList` — opens `"Untitled"` via `OpenNote`, deletes via `Delete` (`notes.length === 1`, `"Groceries"` remains); then deletes `"Groceries"` via `DeleteNote` (`isEmpty: true`, `notes: []`).

### Run Command
```bash
node tests/note-app.test.ts
```
All 5 tests must pass (`pass 5`, `fail 0`) with the zero-network guard (`globalThis.fetch` throws) active.

---

## 6. UI Layer Guidelines for the Target Framework

When building the actual UI in the target framework (React, Flutter, SwiftUI, Jetpack Compose, etc.):
- Bind screens to **typed UI state** (e.g., `NotesListUiState`, `NoteDetailUiState`), not raw JSON dictionaries.
- Map `navigator.introspect()` → typed UI state in a single root wiring component (`App`), keeping screen components free of JSON parsing and business logic.
- Wire platform back navigation (browser back / Android `BackHandler` / iOS navigation back) to `goBack` when `NoteDetail` is active.
