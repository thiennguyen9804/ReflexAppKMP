# Tasks: Typed Screen State

**Feature:** 003-typed-screen-state
**Spec:** [spec.md](spec.md)
**Plan:** [plan.md](plan.md)
**Generated:** 2026-11-30

---

## Implementation Strategy

**MVP scope:** T001–T007 (all phases are small and tightly coupled; complete sequentially)

**Delivery order:**
1. Create typed state data classes + mappers (`UiState.kt`) — foundation for everything else
2. Update screen composables to accept typed state (US1 + US2 — parallelizable after T002)
3. Update `App.kt` wiring to call mappers and pass typed state (US3 — depends on T003 + T004)
4. Build & verify (US4)

---

## Phase 1: Setup (Foundational)

- [X] T001 Review existing `shared/src/ui/NotesListScreen.kt`, `NoteDetailScreen.kt`, and `App.kt` to confirm all current JSON field accesses before writing any new code

---

## Phase 2: Typed UI State Classes (US1 + US2 foundation)

- [X] T002 [US1] [US2] Create `shared/src/ui/UiState.kt` with the following data classes and factory functions:
  - `data class NoteSummaryUi(val id: String, val title: String, val preview: String, val updatedAt: Long)`
  - `data class NotesListUiState(val notes: List<NoteSummaryUi> = emptyList(), val isEmpty: Boolean = true, val errorMessage: String? = null)` with `companion object { fun from(json: JsonObject): NotesListUiState }` — mapper reads `"notes"` (JsonArray → List<NoteSummaryUi>), `"isEmpty"` (Boolean, default true), `"errorMessage"` (JsonNull → null)
  - `data class NoteDetailUiState(val noteId: String? = null, val title: String = "", val body: String = "", val hasUnsavedChanges: Boolean = false, val isNewNote: Boolean = true, val errorMessage: String? = null)` with `companion object { fun from(json: JsonObject): NoteDetailUiState }` — mapper reads `"noteId"` (JsonNull → null), `"title"`, `"body"`, `"hasUnsavedChanges"`, `"isNewNote"`, `"errorMessage"` (JsonNull → null)
  - See [contracts/ui-state-mapping.md](contracts/ui-state-mapping.md) for exact field-by-field mapping including null-handling rules

---

## Phase 3: Notes List Screen — Typed State (US1)

- [X] T003 [US1] Update `shared/src/ui/NotesListScreen.kt`: change composable signature from `state: JsonObject` to `state: NotesListUiState`; replace `state["isEmpty"]?.jsonPrimitive?.booleanOrNull ?: true` with `state.isEmpty`; replace `state["notes"]?.jsonArray?.map { it.jsonObject }` with `state.notes`; replace all per-note field accesses (`note["id"]?.jsonPrimitive?.content`) with `note.id`, `note.title`, `note.preview`; remove all `kotlinx.serialization.json.*` imports

- [X] T004 [P] [US1] Add or update `@Preview` composable in `shared/src/ui/NotesListScreen.kt` to construct `NotesListUiState(notes = listOf(NoteSummaryUi(id = "1", title = "Sample Note", preview = "Preview text", updatedAt = 0L)), isEmpty = false)` directly — no JSON construction

---

## Phase 4: Note Detail Screen — Typed State (US2)

- [X] T005 [P] [US2] Update `shared/src/ui/NoteDetailScreen.kt`: change composable signature from `state: JsonObject` to `state: NoteDetailUiState`; replace `state["title"]?.jsonPrimitive?.content ?: ""` with `state.title`; replace `state["body"]?.jsonPrimitive?.content ?: ""` with `state.body`; replace `state["isNewNote"]?.jsonPrimitive?.booleanOrNull ?: true` with `state.isNewNote`; replace the `JsonNull` check for `errorMessage` with `state.errorMessage`; remove all `kotlinx.serialization.json.*` imports including `JsonNull`

- [X] T006 [P] [US2] Add or update `@Preview` composable in `shared/src/ui/NoteDetailScreen.kt` to construct `NoteDetailUiState(title = "Sample", body = "Body text", isNewNote = false)` directly — no JSON construction

---

## Phase 5: App Wiring — Typed State (US3)

- [X] T007 [US3] Update `shared/src/App.kt`:
  - After `val focused = remember(version) { navigator.introspect() }`, add:
    `val listState = remember(version) { NotesListUiState.from(focused.state) }`
    `val detailState = remember(version) { NoteDetailUiState.from(focused.state) }`
  - In the `if (isDetail)` branch: change `NotesListScreen(state = focused.state, ...)` to `NotesListScreen(state = listState, ...)`
  - In the `else` branch: change `NoteDetailScreen(state = focused.state, ...)` to `NoteDetailScreen(state = detailState, ...)`
  - Import `NotesListUiState` and `NoteDetailUiState` from `org.example.reflexarchkmp.ui`
  - Remove any now-unused `JsonObject` / `buildJsonObject` import if no longer referenced directly in `App.kt`

---

## Phase 6: Build & Verify (US4)

- [X] T008 [US4] Build the Android app by running `.\kotlin.bat build -m androidApp` from the project root (outside sandbox); confirm exit code 0 and "Build successful" output

- [X] T009 [US4] Run grep verification: execute `Select-String -Path "shared\src\ui\NotesListScreen.kt","shared\src\ui\NoteDetailScreen.kt" -Pattern "jsonPrimitive|jsonArray|jsonObject|booleanOrNull|JsonObject"` and confirm zero matches

- [X] T010 [US4] Run grey-box behavioral tests: execute `.\kotlin.bat build -m jvm-bridge` then `node tests/note-app.test.ts`; confirm all 5 tests pass and exit code 0

---

## Dependency Graph

```
T001 (review)
  └── T002 (UiState.kt — data classes + mappers)
        ├── T003 (NotesListScreen typed) ──→ T004 [P] (NotesListScreen preview)
        ├── T005 [P] (NoteDetailScreen typed) ──→ T006 [P] (NoteDetailScreen preview)
        └── T003 + T005 ──→ T007 (App.kt wiring)
                               ├── T008 (build)
                               ├── T009 [P] (grep verify)
                               └── T010 (grey-box tests)
```

**Parallelizable after T002:** T003 and T005 can run in parallel (different files).
**Parallelizable after T007:** T008, T009, T010 can run in any order.

---

## Independent Test Criteria Per User Story

| Story | Test Criterion |
|-------|---------------|
| US1 | `NotesListScreen` composable accepts `NotesListUiState` and compiles; zero JSON imports in file |
| US2 | `NoteDetailScreen` composable accepts `NoteDetailUiState` and compiles; zero JSON imports in file |
| US3 | `App.kt` calls `NotesListUiState.from(...)` and `NoteDetailUiState.from(...)` before passing to screens |
| US4 | `.\kotlin.bat build -m androidApp` exits 0; `node tests/note-app.test.ts` all 5 pass |

---

## Parallel Execution Examples

**Parallel window 1** (after T002 completes):
- Agent A: T003 → T004
- Agent B: T005 → T006

**Sequential after window 1:**
- T007 (depends on T003 + T005)
- T008, T009, T010 (all depend on T007)
